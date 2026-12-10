package com.example.demo;

import javafx.beans.property.SimpleStringProperty;

public class Person {
    private SimpleStringProperty pip = new SimpleStringProperty("");
    private SimpleStringProperty phone = new SimpleStringProperty("");
    private String email = "";
    private String address = "";
    private String notes = "";

    public Person() {
    }

    public Person(String name, String phone) {
        this.pip = new SimpleStringProperty(name);
        this.phone =new SimpleStringProperty(phone);
    }

    public String getPip() {
        return pip.get();
    }

    public Person(String name, String phone, String email, String address, String notes) {
        this(name, phone);
        this.email = email;
        this.address = address;
        this.notes = notes;
    }

    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getNotes() { return notes; }
    public void setEmail(String email) { this.email = email; }
    public void setAddress(String address) { this.address = address; }
    public void setNotes(String notes) { this.notes = notes; }

    public SimpleStringProperty pipProperty() {
        return pip;
    }

    public void setPip(String name) {
        this.pip.set(name);
    }

    public String getPhone() {
        return phone.get();
    }

    public SimpleStringProperty phoneProperty() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone.set(phone);
    }
}
