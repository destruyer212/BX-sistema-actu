package com.factura.sistemafactura.dto.sunat;

import java.util.ArrayList;
import java.util.List;

public class SunatUblView {
    private Header header;
    private Totals totals;
    private List<PaymentTerm> paymentTerms = new ArrayList<>();
    private List<Item> items = new ArrayList<>();

    public Header getHeader() {
        return header;
    }

    public void setHeader(Header header) {
        this.header = header;
    }

    public Totals getTotals() {
        return totals;
    }

    public void setTotals(Totals totals) {
        this.totals = totals;
    }

    public List<PaymentTerm> getPaymentTerms() {
        return paymentTerms;
    }

    public void setPaymentTerms(List<PaymentTerm> paymentTerms) {
        this.paymentTerms = paymentTerms;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public static class Header {
        private String invoiceTypeCode;
        private String id;
        private String issueDate;
        private String issueTime;
        private String currency;
        private Party supplier;
        private Party customer;

        public String getInvoiceTypeCode() {
            return invoiceTypeCode;
        }

        public void setInvoiceTypeCode(String invoiceTypeCode) {
            this.invoiceTypeCode = invoiceTypeCode;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getIssueDate() {
            return issueDate;
        }

        public void setIssueDate(String issueDate) {
            this.issueDate = issueDate;
        }

        public String getIssueTime() {
            return issueTime;
        }

        public void setIssueTime(String issueTime) {
            this.issueTime = issueTime;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public Party getSupplier() {
            return supplier;
        }

        public void setSupplier(Party supplier) {
            this.supplier = supplier;
        }

        public Party getCustomer() {
            return customer;
        }

        public void setCustomer(Party customer) {
            this.customer = customer;
        }
    }

    public static class Party {
        private String docType;
        private String docNumber;
        private String name;
        private Address address;

        public String getDocType() {
            return docType;
        }

        public void setDocType(String docType) {
            this.docType = docType;
        }

        public String getDocNumber() {
            return docNumber;
        }

        public void setDocNumber(String docNumber) {
            this.docNumber = docNumber;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Address getAddress() {
            return address;
        }

        public void setAddress(Address address) {
            this.address = address;
        }
    }

    public static class Address {
        private String ubigeo;
        private String street;
        private String city;
        private String region;
        private String district;
        private String country;

        public String getUbigeo() {
            return ubigeo;
        }

        public void setUbigeo(String ubigeo) {
            this.ubigeo = ubigeo;
        }

        public String getStreet() {
            return street;
        }

        public void setStreet(String street) {
            this.street = street;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getRegion() {
            return region;
        }

        public void setRegion(String region) {
            this.region = region;
        }

        public String getDistrict() {
            return district;
        }

        public void setDistrict(String district) {
            this.district = district;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }
    }

    public static class Totals {
        private String lineExtensionAmount;
        private String taxAmount;
        private String payableAmount;

        public String getLineExtensionAmount() {
            return lineExtensionAmount;
        }

        public void setLineExtensionAmount(String lineExtensionAmount) {
            this.lineExtensionAmount = lineExtensionAmount;
        }

        public String getTaxAmount() {
            return taxAmount;
        }

        public void setTaxAmount(String taxAmount) {
            this.taxAmount = taxAmount;
        }

        public String getPayableAmount() {
            return payableAmount;
        }

        public void setPayableAmount(String payableAmount) {
            this.payableAmount = payableAmount;
        }
    }

    public static class PaymentTerm {
        private String id;
        private String paymentMeansId;
        private String amount;
        private String dueDate;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getPaymentMeansId() {
            return paymentMeansId;
        }

        public void setPaymentMeansId(String paymentMeansId) {
            this.paymentMeansId = paymentMeansId;
        }

        public String getAmount() {
            return amount;
        }

        public void setAmount(String amount) {
            this.amount = amount;
        }

        public String getDueDate() {
            return dueDate;
        }

        public void setDueDate(String dueDate) {
            this.dueDate = dueDate;
        }
    }

    public static class Item {
        private String lineId;
        private String itemId;
        private String description;
        private String quantity;
        private String lineExtensionAmount;
        private String taxAmount;

        public String getLineId() {
            return lineId;
        }

        public void setLineId(String lineId) {
            this.lineId = lineId;
        }

        public String getItemId() {
            return itemId;
        }

        public void setItemId(String itemId) {
            this.itemId = itemId;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getQuantity() {
            return quantity;
        }

        public void setQuantity(String quantity) {
            this.quantity = quantity;
        }

        public String getLineExtensionAmount() {
            return lineExtensionAmount;
        }

        public void setLineExtensionAmount(String lineExtensionAmount) {
            this.lineExtensionAmount = lineExtensionAmount;
        }

        public String getTaxAmount() {
            return taxAmount;
        }

        public void setTaxAmount(String taxAmount) {
            this.taxAmount = taxAmount;
        }
    }
}
