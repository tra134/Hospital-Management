package com.Hospital.api.modules.account.constant;

/**
 * Roles offered by the demo login (app.demo.enabled). The constant names are the role strings that
 * /api/auth/check-info returns, so the frontend sends the same value it later receives.
 */
public enum DemoRole {
    Admin("Demo Quản trị viên"),
    User("Demo Bệnh nhân"),
    Doctor("Demo Bác sĩ"),
    HeadDoctor("Demo Trưởng khoa"),
    Nurse("Demo Y tá"),
    HeadNurse("Demo Điều dưỡng trưởng"),
    Cashier("Demo Thu ngân"),
    Pharmacist("Demo Dược sĩ"),
    SupportAgent("Demo Hỗ trợ"),
    LaboratoryTechnician("Demo Kỹ thuật viên XN");

    private final String fullName;

    DemoRole(String fullName) {
        this.fullName = fullName;
    }

    public String fullName() {
        return fullName;
    }

    public String email() {
        return "demo." + name().toLowerCase() + "@demo.local";
    }
}
