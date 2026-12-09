import { describe, it, expect } from "vitest";
import { isStrongPassword, countPassedRules } from "./passwordRules";

describe("passwordRules", () => {
    it("mat khau manh hop le", () => {
        expect(isStrongPassword("Abcdef1!")).toBe(true);
    });
    it("thieu chu hoa", () => {
        expect(isStrongPassword("abcdef1!")).toBe(false);
    });
    it("qua ngan", () => {
        expect(isStrongPassword("Ab1!")).toBe(false);
    });
    it("dem so quy tac dat", () => {
        expect(countPassedRules("abc")).toBe(1);
        expect(countPassedRules("Abcdef1!")).toBe(5);
    });
});

import { validateChangePassword, PASSWORD_MESSAGES } from "./passwordRules";

describe("validateChangePassword", () => {
    it("thieu truong: bao loi bat buoc", () => {
        const e = validateChangePassword({ currentPassword: "", newPassword: "", confirmPassword: "" });
        expect(e.currentPassword).toBe(PASSWORD_MESSAGES.REQUIRED_CURRENT);
        expect(e.newPassword).toBe(PASSWORD_MESSAGES.REQUIRED_NEW);
    });
    it("mat khau moi trung mat khau cu", () => {
        const e = validateChangePassword({ currentPassword: "Abcdef1!", newPassword: "Abcdef1!", confirmPassword: "Abcdef1!" });
        expect(e.newPassword).toBe(PASSWORD_MESSAGES.SAME_AS_CURRENT);
    });
    it("xac nhan khong khop", () => {
        const e = validateChangePassword({ currentPassword: "Old1234!", newPassword: "Abcdef1!", confirmPassword: "Abcdef1?" });
        expect(e.confirmPassword).toBe(PASSWORD_MESSAGES.CONFIRM_WRONG);
    });
    it("hop le: khong co loi", () => {
        const e = validateChangePassword({ currentPassword: "Old1234!", newPassword: "Abcdef1!", confirmPassword: "Abcdef1!" });
        expect(e).toEqual({});
    });
});
