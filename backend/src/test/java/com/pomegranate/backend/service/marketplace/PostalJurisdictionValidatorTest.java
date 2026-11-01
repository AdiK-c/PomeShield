package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PostalJurisdictionValidatorTest {

    @Test
    @DisplayName("Audit 1: Official Indian GST schedule contains all 39 recognized State / UT codes (including code 25)")
    void testAllRecognizedGstStateCodes() {
        Map<String, String> recognized = PostalJurisdictionValidator.RECOGNIZED_GST_STATE_CODES;
        assertThat(recognized).hasSize(39);

        // All 28 States
        assertThat(recognized.get("02")).isEqualTo("Himachal Pradesh");
        assertThat(recognized.get("03")).isEqualTo("Punjab");
        assertThat(recognized.get("05")).isEqualTo("Uttarakhand");
        assertThat(recognized.get("06")).isEqualTo("Haryana");
        assertThat(recognized.get("08")).isEqualTo("Rajasthan");
        assertThat(recognized.get("09")).isEqualTo("Uttar Pradesh");
        assertThat(recognized.get("10")).isEqualTo("Bihar");
        assertThat(recognized.get("11")).isEqualTo("Sikkim");
        assertThat(recognized.get("12")).isEqualTo("Arunachal Pradesh");
        assertThat(recognized.get("13")).isEqualTo("Nagaland");
        assertThat(recognized.get("14")).isEqualTo("Manipur");
        assertThat(recognized.get("15")).isEqualTo("Mizoram");
        assertThat(recognized.get("16")).isEqualTo("Tripura");
        assertThat(recognized.get("17")).isEqualTo("Meghalaya");
        assertThat(recognized.get("18")).isEqualTo("Assam");
        assertThat(recognized.get("19")).isEqualTo("West Bengal");
        assertThat(recognized.get("20")).isEqualTo("Jharkhand");
        assertThat(recognized.get("21")).isEqualTo("Odisha");
        assertThat(recognized.get("22")).isEqualTo("Chhattisgarh");
        assertThat(recognized.get("23")).isEqualTo("Madhya Pradesh");
        assertThat(recognized.get("24")).isEqualTo("Gujarat");
        assertThat(recognized.get("27")).isEqualTo("Maharashtra");
        assertThat(recognized.get("29")).isEqualTo("Karnataka");
        assertThat(recognized.get("30")).isEqualTo("Goa");
        assertThat(recognized.get("32")).isEqualTo("Kerala");
        assertThat(recognized.get("33")).isEqualTo("Tamil Nadu");
        assertThat(recognized.get("36")).isEqualTo("Telangana");
        assertThat(recognized.get("37")).isEqualTo("Andhra Pradesh");

        // All 8 Union Territories
        assertThat(recognized.get("01")).isEqualTo("Jammu and Kashmir");
        assertThat(recognized.get("04")).isEqualTo("Chandigarh");
        assertThat(recognized.get("07")).isEqualTo("Delhi");
        assertThat(recognized.get("26")).isEqualTo("Dadra and Nagar Haveli and Daman and Diu");
        assertThat(recognized.get("31")).isEqualTo("Lakshadweep");
        assertThat(recognized.get("34")).isEqualTo("Puducherry");
        assertThat(recognized.get("35")).isEqualTo("Andaman and Nicobar Islands");
        assertThat(recognized.get("38")).isEqualTo("Ladakh");

        // 2 Legacy codes
        assertThat(recognized.get("25")).isEqualTo("Daman and Diu (Legacy / Merged into 26)");
        assertThat(recognized.get("28")).isEqualTo("Andhra Pradesh (Legacy)");

        // 1 Special Statutory Offshore Territory code
        assertThat(recognized.get("97")).isEqualTo("Other Territory");
    }

    @Test
    @DisplayName("Audit 2: Every uniquely mapped supported postal prefix verifies exactly 1-to-1")
    void testEveryUniquelyMappedPrefix() {
        Map<String, String> uniqueMap = PostalJurisdictionValidator.UNAMBIGUOUS_PREFIX_MAP;
        assertThat(uniqueMap).isNotEmpty();

        for (Map.Entry<String, String> entry : uniqueMap.entrySet()) {
            String prefix = entry.getKey();
            String expectedState = entry.getValue();

            // Form a 6-digit test PIN e.g. "41" -> "410001"
            String testPin = prefix + "0001";

            // 1. With state omitted -> safely derived
            String derived = PostalJurisdictionValidator.validateAndVerifyDeliveryState(null, testPin);
            assertThat(derived).isEqualTo(expectedState);

            // 2. With matching state supplied -> accepted
            String verified = PostalJurisdictionValidator.validateAndVerifyDeliveryState(expectedState, testPin);
            assertThat(verified).isEqualTo(expectedState);

            // 3. Compatibility check returns true
            assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(testPin, expectedState)).isTrue();

            // 4. Mismatched state -> strictly rejected
            String conflictingState = expectedState.equals("27") ? "29" : "27";
            assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState(conflictingState, testPin))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Delivery state and pincode mismatch");
        }
    }

    @ParameterizedTest
    @CsvSource({
            "16, 160001, 03, Punjab",
            "16, 160017, 04, Chandigarh",
            "19, 190001, 01, Jammu and Kashmir",
            "19, 194101, 38, Ladakh",
            "24, 248001, 05, Uttarakhand",
            "24, 241001, 09, Uttar Pradesh",
            "26, 263001, 05, Uttarakhand",
            "26, 261001, 09, Uttar Pradesh",
            "39, 390001, 24, Gujarat",
            "39, 396210, 26, Dadra and Nagar Haveli and Daman and Diu (Daman)",
            "39, 396230, 26, Dadra and Nagar Haveli and Daman and Diu (Silvassa)",
            "40, 400001, 27, Maharashtra",
            "40, 403001, 30, Goa",
            "60, 600001, 33, Tamil Nadu",
            "60, 605001, 34, Puducherry",
            "68, 682001, 32, Kerala",
            "68, 682551, 31, Lakshadweep",
            "73, 734001, 19, West Bengal",
            "73, 737101, 11, Sikkim",
            "74, 741001, 19, West Bengal",
            "74, 744101, 35, Andaman and Nicobar Islands",
            "79, 791111, 12, Arunachal Pradesh",
            "79, 797001, 13, Nagaland",
            "79, 795001, 14, Manipur",
            "79, 796001, 15, Mizoram",
            "79, 799001, 16, Tripura",
            "79, 793001, 17, Meghalaya",
            "81, 812001, 10, Bihar",
            "81, 814112, 20, Jharkhand"
    })
    @DisplayName("Audit 3: Ambiguous prefixes require explicit declaration and accept valid candidate states")
    void testAmbiguousPrefixesWithCandidates(String prefix, String pincode, String candidateState, String stateName) {
        // 1. Must be recognized as ambiguous
        assertThat(PostalJurisdictionValidator.isAmbiguousPrefix(prefix)).isTrue();

        // 2. Omitted state MUST throw BadRequestException and never silently derive
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState(null, pincode))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Ambiguous postal PIN prefix")
                .hasMessageContaining("An explicit delivery state code is required");

        // 3. With valid candidate state -> accepted
        String result = PostalJurisdictionValidator.validateAndVerifyDeliveryState(candidateState, pincode);
        assertThat(result).isEqualTo(candidateState);

        // 4. Compatibility check returns true for candidate
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(pincode, candidateState)).isTrue();

        // 5. With non-candidate state (e.g. "08" Rajasthan) -> rejected with mismatch
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("08", pincode))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery state and pincode mismatch");
    }

    @ParameterizedTest
    @CsvSource({
            "362520, Diu Town Head / Sub Post Office",
            "362540, Ghoghla Sub Post Office",
            "362570, Vanakbara Sub Post Office / Bucharwada"
    })
    @DisplayName("Audit 3B: Verified Diu PIN codes correctly resolve to UT 26 and reject Gujarat (state code 24)")
    void testVerifiedDiuPincodes(String diuPin, String locationName) {
        // 1. Must be in authoritative DIU_PINCODES set
        assertThat(PostalJurisdictionValidator.DIU_PINCODES).contains(diuPin);

        // 2. Omitted state safely derives UT 26
        String derived = PostalJurisdictionValidator.validateAndVerifyDeliveryState(null, diuPin);
        assertThat(derived).isEqualTo("26");

        // 3. Direct resolution returns UT 26
        assertThat(PostalJurisdictionValidator.resolveUniqueStateCodeFromPincode(diuPin)).isEqualTo("26");

        // 4. Declared with UT 26 -> accepted
        String verified = PostalJurisdictionValidator.validateAndVerifyDeliveryState("26", diuPin);
        assertThat(verified).isEqualTo("26");

        // 5. Compatible with UT 26
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(diuPin, "26")).isTrue();

        // 6. INCOMPATIBLE with Gujarat (state code 24) -> false and throws BadRequestException
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(diuPin, "24")).isFalse();
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("24", diuPin))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("belongs to Diu (Dadra and Nagar Haveli and Daman and Diu, state code 26)");
    }

    @ParameterizedTest
    @CsvSource({
            "360001, Rajkot GPO",
            "361001, Jamnagar Head Post Office",
            "362001, Junagadh Head Post Office",
            "363001, Surendranagar",
            "364001, Bhavnagar Head Post Office",
            "365601, Amreli"
    })
    @DisplayName("Audit 3C: Ordinary Gujarat prefix 36 PIN codes cannot be falsely declared for Diu (state code 26)")
    void testOrdinaryGujaratPrefix36CannotBeDeclaredDiu(String gujaratPin, String cityName) {
        // 1. Must NOT be in DIU_PINCODES
        assertThat(PostalJurisdictionValidator.DIU_PINCODES).doesNotContain(gujaratPin);

        // 2. Omitted state safely derives Gujarat (state code 24)
        String derived = PostalJurisdictionValidator.validateAndVerifyDeliveryState(null, gujaratPin);
        assertThat(derived).isEqualTo("24");

        // 3. Direct resolution returns Gujarat (24)
        assertThat(PostalJurisdictionValidator.resolveUniqueStateCodeFromPincode(gujaratPin)).isEqualTo("24");

        // 4. Declared with Gujarat (24) -> accepted
        String verified = PostalJurisdictionValidator.validateAndVerifyDeliveryState("24", gujaratPin);
        assertThat(verified).isEqualTo("24");

        // 5. Compatible with Gujarat
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(gujaratPin, "24")).isTrue();

        // 6. Falsely declared as Diu (state code 26) -> STRICTLY REJECTED
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(gujaratPin, "26")).isFalse();
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("26", gujaratPin))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("belongs to Gujarat (state code 24) and cannot be declared for Diu (state code 26)");
    }

    @ParameterizedTest
    @CsvSource({
            "560001, Bengaluru GPO",
            "560025, Bengaluru Richmond Town",
            "562123, Ramanagara / Bengaluru Rural",
            "563101, Kolar Head Post Office"
    })
    @DisplayName("Audit 3D: Ordinary Karnataka prefix 56 civilian PIN codes are valid Karnataka (NOT APS)")
    void testCivilianKarnatakaPrefix56Validation(String civilianPin, String locality) {
        // 1. Omitted state safely derives Karnataka (29)
        String derived = PostalJurisdictionValidator.validateAndVerifyDeliveryState(null, civilianPin);
        assertThat(derived).isEqualTo("29");

        // 2. Direct resolution returns Karnataka (29)
        assertThat(PostalJurisdictionValidator.resolveUniqueStateCodeFromPincode(civilianPin)).isEqualTo("29");

        // 3. Declared with Karnataka (29) -> accepted
        String verified = PostalJurisdictionValidator.validateAndVerifyDeliveryState("29", civilianPin);
        assertThat(verified).isEqualTo("29");

        // 4. Compatible with Karnataka
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState(civilianPin, "29")).isTrue();

        // 5. Mismatched state (e.g. Maharashtra 27) -> rejected
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", civilianPin))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery state and pincode mismatch");
    }

    @Test
    @DisplayName("Audit 4: Code 97 (Other Territory) is recognized for GST but rejected for physical delivery")
    void testOtherTerritoryHandling() {
        // 1. Recognized as statutory GST code under Section 2(81) CGST Act, 2017
        assertThat(PostalJurisdictionValidator.isRecognizedGstStateCode("97")).isTrue();

        // 2. Ineligible for physical delivery
        assertThat(PostalJurisdictionValidator.isEligiblePhysicalDeliveryJurisdiction("97")).isFalse();
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("413304", "97")).isFalse();

        // 3. Validation for delivery throws BadRequestException citing statutory residuary status
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("97", "413304"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("is a residuary statutory jurisdiction under Section 2(81) of the CGST Act, 2017 and is not an eligible physical delivery jurisdiction");
    }

    @Test
    @DisplayName("Audit 5: Legacy Code 25 (Daman & Diu) preserves historical GSTIN identity while delivery maps to 26")
    void testLegacyCode25Handling() {
        // 1. Recognized as GST state code (for seller GSTIN validation)
        assertThat(PostalJurisdictionValidator.isRecognizedGstStateCode("25")).isTrue();

        // 2. Exact GSTIN registered state code identity is strictly preserved (never silently rewritten)
        assertThat(PostalJurisdictionValidator.normalizeStateCode("25")).isEqualTo("25");

        // 3. Current physical delivery normalizes to active unified UT code 26
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("25", "396210")).isEqualTo("26");
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("25", "362520")).isEqualTo("26");
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("Daman and Diu", "396210")).isEqualTo("26");
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("DD", "396210")).isEqualTo("26");

        // 4. Delivery validation with "25" maps to active UT 26 and verifies with Daman (396210) or Diu (362520)
        String verifiedDaman = PostalJurisdictionValidator.validateAndVerifyDeliveryState("25", "396210");
        assertThat(verifiedDaman).isEqualTo("26");

        String verifiedDiu = PostalJurisdictionValidator.validateAndVerifyDeliveryState("25", "362520");
        assertThat(verifiedDiu).isEqualTo("26");
    }

    @Test
    @DisplayName("Audit 5B: Legacy Code 28 preserves historical GSTIN identity while delivery resolves to AP (37) or Telangana (36)")
    void testLegacyCode28Handling() {
        // 1. Recognized as statutory GST state code for legacy records
        assertThat(PostalJurisdictionValidator.isRecognizedGstStateCode("28")).isTrue();

        // 2. Exact GSTIN registered state code identity is strictly preserved (never silently rewritten to 37)
        assertThat(PostalJurisdictionValidator.normalizeStateCode("28")).isEqualTo("28");

        // 3. Current Andhra Pradesh (37) and Telangana (36) retain their distinct identities
        assertThat(PostalJurisdictionValidator.normalizeStateCode("37")).isEqualTo("37");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("AP")).isEqualTo("37");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Andhra Pradesh")).isEqualTo("37");

        assertThat(PostalJurisdictionValidator.normalizeStateCode("36")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("TS")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("TG")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Telangana")).isEqualTo("36");

        // 4. Physical delivery with legacy code 28 resolves according to India Post PIN routing
        // Vijayawada, Krishna District, Andhra Pradesh (520001) -> resolves to active AP 37
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("28", "520001")).isEqualTo("37");
        assertThat(PostalJurisdictionValidator.validateAndVerifyDeliveryState("28", "520001")).isEqualTo("37");
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("520001", "28")).isTrue();
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("520001", "37")).isTrue();

        // Hyderabad GPO, Telangana (500001) -> resolves to active Telangana 36
        assertThat(PostalJurisdictionValidator.normalizeDeliveryStateCode("28", "500001")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.validateAndVerifyDeliveryState("28", "500001")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("500001", "28")).isTrue();
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("500001", "36")).isTrue();

        // Mismatched cross-check: AP pincode (520001) declared with Telangana (36) -> rejected
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("520001", "36")).isFalse();
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("36", "520001"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery state and pincode mismatch");

        // Mismatched cross-check: Telangana pincode (500001) declared with AP (37) -> rejected
        assertThat(PostalJurisdictionValidator.isPincodeCompatibleWithState("500001", "37")).isFalse();
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("37", "500001"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery state and pincode mismatch");
    }

    @ParameterizedTest
    @CsvSource({
            "900056, 1 CBPO (56 APO)",
            "900099, 2 CBPO (99 APO)",
            "901234, Army Postal Service Field Post Office",
            "990001, Army Postal Service Base Post Office"
    })
    @DisplayName("Audit 6A: Army Postal Service Zone 9 PIN codes (including 56 APO / 99 APO) are rejected")
    void testArmyPostalServiceZone9Rejection(String apsPin, String apsDesc) {
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", apsPin))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Army Postal Service (APS/FPO) Zone 9 (including 56 APO / 99 APO)");
    }

    @Test
    @DisplayName("Audit 6B: Malformed, non-numeric and blank PIN codes are rejected")
    void testInvalidPostalPinCodes() {
        // Starting with 0
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", "012345"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode must be a valid 6-digit Indian postal code");

        // Too short
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", "41330"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode must be a valid 6-digit Indian postal code");

        // Too long
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", "4133041"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode must be a valid 6-digit Indian postal code");

        // Alphabetic / Special characters
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", "41330A"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode must be a valid 6-digit Indian postal code");

        // Null / Blank
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode is mandatory");

        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("27", "   "))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Delivery pincode is mandatory");
    }

    @Test
    @DisplayName("Audit 7: Unknown GST state codes are rejected")
    void testUnknownGstStateCodes() {
        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("99", "413304"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown GST state code");

        assertThatThrownBy(() -> PostalJurisdictionValidator.validateAndVerifyDeliveryState("XX", "413304"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unknown GST state code");
    }

    @Test
    @DisplayName("Audit 8: Normalization handles common abbreviations and full state names across India")
    void testStateNormalization() {
        // States
        assertThat(PostalJurisdictionValidator.normalizeStateCode("MH")).isEqualTo("27");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Maharashtra")).isEqualTo("27");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("ka")).isEqualTo("29");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Karnataka")).isEqualTo("29");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("GJ")).isEqualTo("24");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("DL")).isEqualTo("07");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("TS")).isEqualTo("36");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("AP")).isEqualTo("37");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("SK")).isEqualTo("11");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Sikkim")).isEqualTo("11");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("AR")).isEqualTo("12");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Arunachal Pradesh")).isEqualTo("12");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("NL")).isEqualTo("13");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Nagaland")).isEqualTo("13");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("MN")).isEqualTo("14");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Manipur")).isEqualTo("14");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("MZ")).isEqualTo("15");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Mizoram")).isEqualTo("15");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("TR")).isEqualTo("16");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Tripura")).isEqualTo("16");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("ML")).isEqualTo("17");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Meghalaya")).isEqualTo("17");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("AS")).isEqualTo("18");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Assam")).isEqualTo("18");

        // UTs
        assertThat(PostalJurisdictionValidator.normalizeStateCode("PY")).isEqualTo("34");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Puducherry")).isEqualTo("34");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("AN")).isEqualTo("35");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Andaman and Nicobar Islands")).isEqualTo("35");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("LD")).isEqualTo("31");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Lakshadweep")).isEqualTo("31");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("CH")).isEqualTo("04");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Chandigarh")).isEqualTo("04");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("LA")).isEqualTo("38");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Ladakh")).isEqualTo("38");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("JK")).isEqualTo("01");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("Jammu and Kashmir")).isEqualTo("01");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("DNHDD")).isEqualTo("26");

        // Raw numbers
        assertThat(PostalJurisdictionValidator.normalizeStateCode("27")).isEqualTo("27");
        assertThat(PostalJurisdictionValidator.normalizeStateCode("06")).isEqualTo("06");
    }

    @Test
    @DisplayName("Audit 10: Union Territories without legislature are distinguished from States and UTs with legislature")
    void testUnionTerritoryWithoutLegislatureDistinction() {
        // UTs without legislature (levying UTGST under Act No. 14 of 2017)
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("04")).isTrue(); // Chandigarh
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("25")).isTrue(); // Daman & Diu (Legacy)
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("26")).isTrue(); // DNH & DD
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("31")).isTrue(); // Lakshadweep
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("35")).isTrue(); // Andaman & Nicobar
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("38")).isTrue(); // Ladakh
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("97")).isTrue(); // Other Territory

        // Full names and abbreviations
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("Chandigarh")).isTrue();
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("CH")).isTrue();
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("Dadra and Nagar Haveli and Daman and Diu")).isTrue();

        // States (levying SGST)
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("27")).isFalse(); // Maharashtra
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("29")).isFalse(); // Karnataka
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("24")).isFalse(); // Gujarat
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("37")).isFalse(); // Andhra Pradesh
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("36")).isFalse(); // Telangana

        // UTs WITH legislature (levying SGST under their own State/UT Acts)
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("01")).isFalse(); // Jammu and Kashmir
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("07")).isFalse(); // Delhi
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("34")).isFalse(); // Puducherry

        // Null / blank / invalid
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature(null)).isFalse();
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("")).isFalse();
        assertThat(PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature("UNKNOWN")).isFalse();
    }
}
