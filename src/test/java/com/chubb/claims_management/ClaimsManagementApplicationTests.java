package com.chubb.claims_management;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"CLAIMANT_PASSWORD=test-claimant-password",
		"OFFICER_PASSWORD=test-officer-password",
		"MANAGER_PASSWORD=test-manager-password"
})
class ClaimsManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
