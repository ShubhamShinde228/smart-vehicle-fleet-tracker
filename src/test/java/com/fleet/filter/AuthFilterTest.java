package com.fleet.filter;

import junit.framework.TestCase;

public class AuthFilterTest extends TestCase {

    public void testDriverCanOnlyOpenCommonPages() {
        assertTrue(AuthFilter.isAuthorized("/dashboard.jsp", "Driver"));
        assertFalse(AuthFilter.isAuthorized("/vehicle-list.jsp", "Driver"));
        assertFalse(AuthFilter.isAuthorized("/mobile-tracking.jsp", "Driver"));
    }

    public void testManagerCanUseFleetOperationsButNotAdminSettings() {
        assertTrue(AuthFilter.isAuthorized("/assign-vehicle", "Manager"));
        assertTrue(AuthFilter.isAuthorized("/get-latest-locations", "Manager"));
        assertFalse(AuthFilter.isAuthorized("/gps-api-config.jsp", "Manager"));
        assertFalse(AuthFilter.isAuthorized("/migrate-passwords", "Manager"));
    }

    public void testAdminCanOpenAdminFeatures() {
        assertTrue(AuthFilter.isAuthorized("/gps-api-config.jsp", "Admin"));
        assertTrue(AuthFilter.isAuthorized("/migrate-passwords", "Admin"));
    }

    public void testUnknownRolesAndRoutesAreDenied() {
        assertFalse(AuthFilter.isAuthorized("/dashboard.jsp", "Auditor"));
        assertFalse(AuthFilter.isAuthorized("/unlisted-page.jsp", "Manager"));
        assertFalse(AuthFilter.isAuthorized("/dashboard.jsp", null));
    }
}
