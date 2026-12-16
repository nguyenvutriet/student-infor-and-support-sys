import { describe, it, expect } from "vitest";
import { normalizeRole, getHomePath } from "./roles";

describe("roles", () => {
    it("bo tien to ROLE_ va chuyen chu thuong", () => {
        expect(normalizeRole("ROLE_STUDENT")).toBe("student");
    });
    it("nhieu role: uu tien admin", () => {
        expect(normalizeRole(["ROLE_STUDENT", "ROLE_ADMIN"])).toBe("admin");
    });
    it("role la: tra ve null", () => {
        expect(normalizeRole("ROLE_X")).toBeNull();
        expect(normalizeRole(undefined)).toBeNull();
    });
    it("trang chu theo role", () => {
        expect(getHomePath({ role: "staff" })).toBe("/staff/notifications");
        expect(getHomePath(null)).toBeNull();
    });
});
