// Supplier.java — المسؤول: عبدالرحمن علي (الجزء 2: الموردون والتنقل والتصميم)
//
// كلاس المورد: مجرد حامل بيانات (Model) لصف واحد من جدول suppliers.
// مفيهوش أي SQL ولا منطق — بس الحقول + constructor + getters/setters.
// الحقول: supplierId (رقم تلقائي)، supplierName، phone، address، active (نشط/معطل).

package com.pharmacy.model;

public class Supplier {
    private int supplierId;
    private String supplierName;
    private String phone;
    private String address;
    // الحقول الخمسة بنفس أعمدة الجدول في الداتا بيز (ما عدا active = is_active 0/1).
    private boolean active;

    // constructor فاضي: ضروري عشان نقدر نعمل كائن ونملا الحقول واحد واحد (زي في شاشة الإضافة).
    // والثاني بياخد كل القيم مرة واحدة، وده اللي بنستخدمه لما نقرأ من الداتا بيز.
    public Supplier() {}

    public Supplier(int supplierId, String supplierName, String phone, String address, boolean active) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.phone = phone;
        this.address = address;
        this.active = active;
    }

    public int getSupplierId() { return supplierId; }
    public void setSupplierId(int supplierId) { this.supplierId = supplierId; }

    // الجيت والست: طرق القراءة والتعديل. مفيش منطق جوه، بس تمرير للقيمة.
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    // السطر ده مهم: ComboBox في شاشة المشتريات بيعرض المورد باستخدام toString،
    // فبنرجّع اسم المورد بس (مش اسم الكلاس ورقم الذاكرة).
    public String toString() {
        return supplierName;
    }
}
