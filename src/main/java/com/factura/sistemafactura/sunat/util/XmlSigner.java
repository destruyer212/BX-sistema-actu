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
            doc.getDocumentElement().setAttribute("Id", "SIGN");

            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (ByteArrayInputStream is = new ByteArrayInputStream(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(pfxPath)))) {
                keyStore.load(is, pfxPassword.toCharArray());
            }
            String alias = keyStore.aliases().nextElement();
            PrivateKey privateKey = (PrivateKey) keyStore.getKey(alias, pfxPassword.toCharArray());
            X509Certificate cert = (X509Certificate) keyStore.getCertificate(alias);

            XMLSignature signature = new XMLSignature(doc, "", XMLSignature.ALGO_ID_SIGNATURE_RSA_SHA256);
            Element root = doc.getDocumentElement();
            root.appendChild(signature.getElement());

            Transforms transforms = new Transforms(doc);
            transforms.addTransform(Transforms.TRANSFORM_ENVELOPED_SIGNATURE);
            transforms.addTransform(Transforms.TRANSFORM_C14N_EXCL_OMIT_COMMENTS);
            signature.addDocument("#SIGN", transforms, "http://www.w3.org/2001/04/xmlenc#sha256");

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
