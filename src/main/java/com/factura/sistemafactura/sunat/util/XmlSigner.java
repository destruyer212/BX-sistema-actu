package com.factura.sistemafactura.sunat.util;

import org.apache.xml.security.Init;
import org.apache.xml.security.signature.XMLSignature;
import org.apache.xml.security.transforms.Transforms;
import org.apache.xml.security.utils.Constants;
import org.apache.xml.security.utils.ElementProxy;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Base64;

public class XmlSigner {

    public SignedXmlResult signXml(String xml, String pfxPath, String pfxPassword) {
        try {
            Init.init();
            ElementProxy.setDefaultPrefix(Constants.SignatureSpecNS, "ds");
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            Document doc = dbf.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            Element root = doc.getDocumentElement();
            if (root.hasAttribute("Id")) {
                root.removeAttribute("Id");
            }

            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (ByteArrayInputStream is = new ByteArrayInputStream(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(pfxPath)))) {
                keyStore.load(is, pfxPassword.toCharArray());
            }
            String alias = keyStore.aliases().nextElement();
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, pfxPassword.toCharArray());
            X509Certificate cert = (X509Certificate) keyStore.getCertificate(alias);

            XMLSignature signature = new XMLSignature(doc, "", XMLSignature.ALGO_ID_SIGNATURE_RSA_SHA256,
                    Transforms.TRANSFORM_C14N_EXCL_OMIT_COMMENTS);
            Element signatureEl = signature.getElement();
            signatureEl.setAttribute("Id", "SIGN");
            signatureEl.setIdAttribute("Id", true);
            Element extensionContent = ensureExtensionContent(doc, root);
            extensionContent.appendChild(signatureEl);

            Transforms transforms = new Transforms(doc);
            transforms.addTransform(Transforms.TRANSFORM_ENVELOPED_SIGNATURE);
            transforms.addTransform(Transforms.TRANSFORM_C14N_EXCL_OMIT_COMMENTS);
            signature.addDocument("", transforms, "http://www.w3.org/2001/04/xmlenc#sha256");

            signature.addKeyInfo(cert);
            signature.addKeyInfo(cert.getPublicKey());
            signature.sign(privateKey);

            String signatureValue = Base64.getEncoder().encodeToString(signature.getSignatureValue());
            return new SignedXmlResult(serialize(doc), signatureValue);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo firmar el XML", ex);
        }
    }

    private String serialize(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        transformer.transform(new DOMSource(doc), new StreamResult(out));
        return out.toString(StandardCharsets.UTF_8);
    }

    private Element ensureExtensionContent(Document doc, Element root) {
        String nsExt = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
        if (!root.hasAttribute("xmlns:ext")) {
            root.setAttribute("xmlns:ext", nsExt);
        }
        Element extensions = null;
        var extNodes = root.getElementsByTagNameNS(nsExt, "UBLExtensions");
        if (extNodes != null && extNodes.getLength() > 0) {
            extensions = (Element) extNodes.item(0);
        }
        if (extensions == null || extensions.getParentNode() != root) {
            extensions = doc.createElementNS(nsExt, "ext:UBLExtensions");
            if (root.getFirstChild() != null) {
                root.insertBefore(extensions, root.getFirstChild());
            } else {
                root.appendChild(extensions);
            }
        } else if (root.getFirstChild() != extensions) {
            root.insertBefore(extensions, root.getFirstChild());
        }

        Element signatureExtension = findSignatureExtension(doc, extensions, nsExt);
        Element content = null;
        var contentNodes = signatureExtension.getElementsByTagNameNS(nsExt, "ExtensionContent");
        if (contentNodes != null && contentNodes.getLength() > 0) {
            content = (Element) contentNodes.item(0);
        }
        if (content == null) {
            content = doc.createElementNS(nsExt, "ext:ExtensionContent");
            signatureExtension.appendChild(content);
        }
        if (hasElementChildren(content)) {
            signatureExtension = createExtension(doc, extensions, nsExt);
            content = doc.createElementNS(nsExt, "ext:ExtensionContent");
            signatureExtension.appendChild(content);
        }
        return content;
    }

    private Element findSignatureExtension(Document doc, Element extensions, String nsExt) {
        Element candidate = null;
        var nodes = extensions.getElementsByTagNameNS(nsExt, "UBLExtension");
        if (nodes != null && nodes.getLength() > 0) {
            for (int i = 0; i < nodes.getLength(); i++) {
                Element current = (Element) nodes.item(i);
                Element content = findExtensionContent(current, nsExt);
                if (content != null && !hasElementChildren(content)) {
                    candidate = current;
                }
            }
            if (candidate != null) {
                return candidate;
            }
            return (Element) nodes.item(nodes.getLength() - 1);
        }
        return createExtension(doc, extensions, nsExt);
    }

    private Element findExtensionContent(Element extension, String nsExt) {
        if (extension == null) {
            return null;
        }
        var contentNodes = extension.getElementsByTagNameNS(nsExt, "ExtensionContent");
        if (contentNodes != null && contentNodes.getLength() > 0) {
            return (Element) contentNodes.item(0);
        }
        return null;
    }

    private Element createExtension(Document doc, Element extensions, String nsExt) {
        Element extension = doc.createElementNS(nsExt, "ext:UBLExtension");
        extensions.appendChild(extension);
        return extension;
    }

    private boolean hasElementChildren(Element element) {
        if (element == null) {
            return false;
        }
        var nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element) {
                return true;
            }
        }
        return false;
    }

    public static class SignedXmlResult {
        private final String xmlFirmado;
        private final String signatureValue;

        public SignedXmlResult(String xmlFirmado, String signatureValue) {
            this.xmlFirmado = xmlFirmado;
            this.signatureValue = signatureValue;
        }

        public String getXmlFirmado() {
            return xmlFirmado;
        }

        public String getSignatureValue() {
            return signatureValue;
        }
    }
}
