package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Authoritative Indian GST and Postal Jurisdiction Verification Service.
 *
 * Architecture & Legal Basis:
 * 1. GST State Codes:
 *    Under the Central Goods and Services Tax (CGST) Act, 2017 and GST Council Rules,
 *    every taxpayer is identified by a 15-character GSTIN whose first 2 digits represent
 *    the official state/UT code as per the Indian Census 2011 state directory.
 *    The 38 recognized state and UT codes cover all 28 states, 8 Union Territories,
 *    and recognized administrative/legacy codes.
 *
 * 2. Postal Index Number (PIN) Routing:
 *    India Post administers the 6-digit National Postal Index Number (PIN) system.
 *    - Digit 1: Postal Zone (1-8 civilian geographical zones, 9 Army Postal Service).
 *    - Digit 2: Sub-zone / Postal Circle.
 *    - Digit 3: Sorting District.
 *    - Digits 4-6: Destination Delivery Post Office.
 *
 * 3. Ambiguity & Address Verification Boundary:
 *    PIN prefix checks provide structural routing consistency validation; they do NOT
 *    constitute independent third-party physical address verification.
 *    Certain 2-digit PIN prefixes span multiple administrative jurisdictions (e.g., 16 for
 *    Punjab and Chandigarh; 79 for six North Eastern states; 40 for Maharashtra and Goa;
 *    24 and 26 for UP and Uttarakhand).
 *    In such ambiguous cases, this validator NEVER silently guesses or derives an uncertain
 *    state code. Instead, an explicit user-declared state code within the valid candidate set
 *    is required.
 */
public final class PostalJurisdictionValidator {

    private static final Logger log = LoggerFactory.getLogger(PostalJurisdictionValidator.class);

    /**
     * Authoritative 39-Entry GST State & Union Territory Schedule.
     * Sources:
     * - Central Board of Indirect Taxes and Customs (CBIC) & GST Council State Code Master List.
     * - E-Way Bill System, National Informatics Centre (https://ewaybillgst.gov.in/).
     * - The Central Goods and Services Tax Act, 2017 (Act No. 12 of 2017), Section 2(81) & Section 2(114).
     * - The Union Territory Goods and Services Tax Act, 2017 (Act No. 14 of 2017), Section 2(8).
     * - The Dadra and Nagar Haveli and Daman and Diu (Merger of Union Territories) Act, 2019 (Act No. 44 of 2019).
     * - The Jammu and Kashmir Reorganisation Act, 2019 (Act No. 34 of 2019).
     *
     * Breakdown:
     * - 28 Active States: 02, 03, 05, 06, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 27, 29, 30, 32, 33, 36, 37
     * - 8 Active Union Territories: 01 (J&K), 04 (Chandigarh), 07 (Delhi), 26 (Dadra & Nagar Haveli and Daman & Diu),
     *                              31 (Lakshadweep), 34 (Puducherry), 35 (Andaman & Nicobar), 38 (Ladakh)
     * - 2 Legacy State/UT Codes (valid in historical GSTINs, normalized to active equivalents for delivery):
     *     25: Daman and Diu (merged into 26 effective 26-Jan-2020 by Act No. 44 of 2019)
     *     28: Andhra Pradesh (Legacy undivided before Telangana bifurcation into 36 & 37 by Act No. 6 of 2014)
     * - 1 Statutory Residuary Code:
     *     97: Other Territory (Section 2(81) CGST Act, 2017 & Section 2(8)(f) UTGST Act, 2017)
     */
    public static final Map<String, String> RECOGNIZED_GST_STATE_CODES = Map.ofEntries(
            Map.entry("01", "Jammu and Kashmir"),
            Map.entry("02", "Himachal Pradesh"),
            Map.entry("03", "Punjab"),
            Map.entry("04", "Chandigarh"),
            Map.entry("05", "Uttarakhand"),
            Map.entry("06", "Haryana"),
            Map.entry("07", "Delhi"),
            Map.entry("08", "Rajasthan"),
            Map.entry("09", "Uttar Pradesh"),
            Map.entry("10", "Bihar"),
            Map.entry("11", "Sikkim"),
            Map.entry("12", "Arunachal Pradesh"),
            Map.entry("13", "Nagaland"),
            Map.entry("14", "Manipur"),
            Map.entry("15", "Mizoram"),
            Map.entry("16", "Tripura"),
            Map.entry("17", "Meghalaya"),
            Map.entry("18", "Assam"),
            Map.entry("19", "West Bengal"),
            Map.entry("20", "Jharkhand"),
            Map.entry("21", "Odisha"),
            Map.entry("22", "Chhattisgarh"),
            Map.entry("23", "Madhya Pradesh"),
            Map.entry("24", "Gujarat"),
            Map.entry("25", "Daman and Diu (Legacy / Merged into 26)"),
            Map.entry("26", "Dadra and Nagar Haveli and Daman and Diu"),
            Map.entry("27", "Maharashtra"),
            Map.entry("28", "Andhra Pradesh (Legacy)"),
            Map.entry("29", "Karnataka"),
            Map.entry("30", "Goa"),
            Map.entry("31", "Lakshadweep"),
            Map.entry("32", "Kerala"),
            Map.entry("33", "Tamil Nadu"),
            Map.entry("34", "Puducherry"),
            Map.entry("35", "Andaman and Nicobar Islands"),
            Map.entry("36", "Telangana"),
            Map.entry("37", "Andhra Pradesh"),
            Map.entry("38", "Ladakh"),
            Map.entry("97", "Other Territory")
    );

    /**
     * Authoritative Set of Indian Union Territories without legislature.
     * Under the Union Territory Goods and Services Tax (UTGST) Act, 2017 (Act No. 14 of 2017),
     * Section 7, intra-UT supplies in these jurisdictions levy UTGST in lieu of SGST:
     * - 04: Chandigarh
     * - 25: Daman and Diu (Legacy / Merged)
     * - 26: Dadra and Nagar Haveli and Daman and Diu
     * - 31: Lakshadweep
     * - 35: Andaman and Nicobar Islands
     * - 38: Ladakh
     * - 97: Other Territory (Section 2(8)(f) UTGST Act)
     *
     * Note: Union Territories with legislature (01 J&K, 07 Delhi, 34 Puducherry)
     * levy SGST under their own respective State GST Acts.
     */
    public static final Set<String> UT_WITHOUT_LEGISLATURE_CODES = Set.of(
            "04", "25", "26", "31", "35", "38", "97"
    );

    /**
     * Checks whether the specified GST state/UT code represents a Union Territory without legislature
     * that levies UTGST rather than SGST on intra-jurisdiction supplies.
     *
     * @param stateCode 2-digit GST state code or state name
     * @return true if the territory levies UTGST; false if it levies SGST
     */
    public static boolean isUnionTerritoryWithoutLegislature(String stateCode) {
        if (stateCode == null || stateCode.isBlank()) {
            return false;
        }
        String normalized = normalizeStateCode(stateCode);
        return UT_WITHOUT_LEGISLATURE_CODES.contains(normalized);
    }

    /**
     * Authoritative Postal PIN Codes for Diu District (Union Territory 26: Dadra & Nagar Haveli and Daman & Diu).
     * Official sources: diu.gov.in and Department of Posts, Government of India (Gujarat Circle, Rajkot Region, Junagadh Division).
     * - 362520: Diu Sub Post Office (Delivery), Diu Zampa SO, Fudam BO
     * - 362540: Ghoghla Sub Post Office (Delivery)
     * - 362570: Vanakbara Sub Post Office (Delivery), Bucharwada (Bhucharvada) BO
     *
     * Note: All other PIN codes beginning with '36' belong strictly to the State of Gujarat (state code 24).
     */
    public static final Set<String> DIU_PINCODES = Set.of("362520", "362540", "362570");

    /**
     * Unambiguous 2-Digit PIN Prefix to GST State Code Mapping.
     * Every prefix here maps strictly 1-to-1 to a single state or Union Territory.
     *
     * Note on Army Postal Service vs civilian prefix 56:
     * - Prefix 56 is an ordinary civilian postal prefix for Karnataka (Bengaluru region, 560001-569999).
     * - Army Postal Service (APS) does NOT use civilian prefix 56. Zone 9 (90xxxx-99xxxx) is the exclusive
     *   functional military mail zone for 1 CBPO (56 APO) and 2 CBPO (99 APO).
     */
    public static final Map<String, String> UNAMBIGUOUS_PREFIX_MAP = Map.ofEntries(
            // Zone 1: Northern
            Map.entry("11", "07"), // Delhi (NCT)
            Map.entry("12", "06"), // Haryana
            Map.entry("13", "06"), // Haryana
            Map.entry("14", "03"), // Punjab
            Map.entry("15", "03"), // Punjab
            Map.entry("17", "02"), // Himachal Pradesh
            Map.entry("18", "01"), // Jammu and Kashmir

            // Zone 2: Northern (UP)
            Map.entry("20", "09"), // Uttar Pradesh
            Map.entry("21", "09"), // Uttar Pradesh
            Map.entry("22", "09"), // Uttar Pradesh
            Map.entry("23", "09"), // Uttar Pradesh
            Map.entry("25", "09"), // Uttar Pradesh
            Map.entry("27", "09"), // Uttar Pradesh
            Map.entry("28", "09"), // Uttar Pradesh

            // Zone 3: Western (Rajasthan, Gujarat)
            Map.entry("30", "08"), // Rajasthan
            Map.entry("31", "08"), // Rajasthan
            Map.entry("32", "08"), // Rajasthan
            Map.entry("33", "08"), // Rajasthan
            Map.entry("34", "08"), // Rajasthan
            Map.entry("36", "24"), // Gujarat (Saurashtra region; verified Diu PINs handled specifically)
            Map.entry("37", "24"), // Gujarat
            Map.entry("38", "24"), // Gujarat

            // Zone 4: Western & Central (Maharashtra, MP, Chhattisgarh)
            Map.entry("41", "27"), // Maharashtra
            Map.entry("42", "27"), // Maharashtra
            Map.entry("43", "27"), // Maharashtra
            Map.entry("44", "27"), // Maharashtra
            Map.entry("45", "23"), // Madhya Pradesh
            Map.entry("46", "23"), // Madhya Pradesh
            Map.entry("47", "23"), // Madhya Pradesh
            Map.entry("48", "23"), // Madhya Pradesh
            Map.entry("49", "22"), // Chhattisgarh

            // Zone 5: Southern (Telangana, Andhra Pradesh, Karnataka)
            Map.entry("50", "36"), // Telangana
            Map.entry("51", "37"), // Andhra Pradesh
            Map.entry("52", "37"), // Andhra Pradesh
            Map.entry("53", "37"), // Andhra Pradesh
            Map.entry("56", "29"), // Karnataka (Bengaluru region - NOT APS)
            Map.entry("57", "29"), // Karnataka
            Map.entry("58", "29"), // Karnataka
            Map.entry("59", "29"), // Karnataka

            // Zone 6: Southern (Tamil Nadu, Kerala)
            Map.entry("61", "33"), // Tamil Nadu
            Map.entry("62", "33"), // Tamil Nadu
            Map.entry("63", "33"), // Tamil Nadu
            Map.entry("64", "33"), // Tamil Nadu
            Map.entry("67", "32"), // Kerala
            Map.entry("69", "32"), // Kerala

            // Zone 7: Eastern (West Bengal, Odisha, Assam)
            Map.entry("70", "19"), // West Bengal
            Map.entry("71", "19"), // West Bengal
            Map.entry("72", "19"), // West Bengal
            Map.entry("75", "21"), // Odisha
            Map.entry("76", "21"), // Odisha
            Map.entry("77", "21"), // Odisha
            Map.entry("78", "18"), // Assam

            // Zone 8: Eastern (Bihar, Jharkhand)
            Map.entry("80", "10"), // Bihar
            Map.entry("82", "20"), // Jharkhand
            Map.entry("83", "20"), // Jharkhand
            Map.entry("84", "10"), // Bihar
            Map.entry("85", "10")  // Bihar
    );

    /**
     * Ambiguous 2-Digit PIN Prefixes and their Candidate GST State Codes.
     * India Post circles where a 2-digit prefix serves multiple distinct states or UTs.
     */
    public static final Map<String, Set<String>> AMBIGUOUS_PREFIX_MAP = Map.ofEntries(
            Map.entry("16", Set.of("03", "04")),                       // Punjab ("03") and Chandigarh ("04")
            Map.entry("19", Set.of("01", "38")),                       // Jammu & Kashmir ("01") and Ladakh ("38")
            Map.entry("24", Set.of("09", "05")),                       // Uttar Pradesh ("09") and Uttarakhand ("05")
            Map.entry("26", Set.of("09", "05")),                       // Uttar Pradesh ("09") and Uttarakhand ("05")
            Map.entry("39", Set.of("24", "26")),                       // Gujarat ("24") and Dadra & Nagar Haveli and Daman & Diu ("26", Silvassa & Daman)
            Map.entry("40", Set.of("27", "30")),                       // Maharashtra ("27") and Goa ("30")
            Map.entry("60", Set.of("33", "34")),                       // Tamil Nadu ("33") and Puducherry ("34")
            Map.entry("68", Set.of("32", "31")),                       // Kerala ("32") and Lakshadweep ("31")
            Map.entry("73", Set.of("19", "11")),                       // West Bengal ("19") and Sikkim ("11")
            Map.entry("74", Set.of("19", "35")),                       // West Bengal ("19") and Andaman & Nicobar Islands ("35")
            Map.entry("79", Set.of("12", "13", "14", "15", "16", "17")), // North Eastern Circle (Arunachal, Nagaland, Manipur, Mizoram, Tripura, Meghalaya)
            Map.entry("81", Set.of("10", "20"))                        // Bihar ("10") and Jharkhand ("20")
    );

    private PostalJurisdictionValidator() {}

    /**
     * Normalizes state input (common two-letter postal abbreviations, full state names, or legacy codes)
     * to the official 2-digit Indian GST state code.
     */
    public static String normalizeStateCode(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String clean = input.trim().toUpperCase();
        return switch (clean) {
            // Zone 1: Northern
            case "01", "JK", "JAMMU AND KASHMIR", "JAMMU & KASHMIR" -> "01";
            case "02", "HP", "HIMACHAL PRADESH" -> "02";
            case "03", "PB", "PUNJAB" -> "03";
            case "04", "CH", "CHANDIGARH" -> "04";
            case "05", "UK", "UA", "UTTARAKHAND", "UTTARANCHAL" -> "05";
            case "06", "HR", "HARYANA" -> "06";
            case "07", "DL", "DELHI", "NEW DELHI", "NCT OF DELHI" -> "07";
            case "38", "LA", "LADAKH" -> "38";

            // Zone 2: Northern
            case "08", "RJ", "RAJASTHAN" -> "08";
            case "09", "UP", "UTTAR PRADESH" -> "09";

            // Zone 3 & 4: Western & Central
            case "10", "BR", "BIHAR" -> "10";
            case "20", "JH", "JHARKHAND" -> "20";
            case "21", "OR", "OD", "ODISHA", "ORISSA" -> "21";
            case "22", "CG", "CT", "CHHATTISGARH" -> "22";
            case "23", "MP", "MADHYA PRADESH" -> "23";
            case "24", "GJ", "GUJARAT" -> "24";
            case "27", "MH", "MAHARASHTRA" -> "27";
            case "30", "GA", "GOA" -> "30";

            // Dadra and Nagar Haveli and Daman and Diu
            case "25" -> "25"; // Preserves historical Daman and Diu GSTIN identity
            case "26", "DN", "DNH", "DADRA AND NAGAR HAVELI", "DADRA & NAGAR HAVELI",
                 "DADRA AND NAGAR HAVELI AND DAMAN AND DIU", "DADRA & NAGAR HAVELI AND DAMAN & DIU",
                 "DNHDD", "DD", "DAMAN", "DIU", "DAMAN AND DIU", "DAMAN & DIU" -> "26";

            // Zone 5 & 6: Southern
            case "28" -> "28"; // Preserves historical undivided Andhra Pradesh GSTIN identity
            case "29", "KA", "KARNATAKA" -> "29";
            case "31", "LD", "LAKSHADWEEP" -> "31";
            case "32", "KL", "KERALA" -> "32";
            case "33", "TN", "TAMIL NADU" -> "33";
            case "34", "PY", "PUDUCHERRY", "PONDICHERRY" -> "34";
            case "35", "AN", "ANDAMAN AND NICOBAR ISLANDS", "ANDAMAN & NICOBAR ISLANDS", "ANDAMAN AND NICOBAR" -> "35";
            case "36", "TS", "TG", "TELANGANA" -> "36";
            case "37", "AP", "ANDHRA PRADESH" -> "37";

            // Zone 7 & Eastern / North Eastern Circle
            case "11", "SK", "SIKKIM" -> "11";
            case "12", "AR", "ARUNACHAL PRADESH" -> "12";
            case "13", "NL", "NAGALAND" -> "13";
            case "14", "MN", "MANIPUR" -> "14";
            case "15", "MZ", "MIZORAM" -> "15";
            case "16", "TR", "TRIPURA" -> "16";
            case "17", "ML", "MEGHALAYA" -> "17";
            case "18", "AS", "ASSAM" -> "18";
            case "19", "WB", "WEST BENGAL" -> "19";

            // Special statutory code (offshore territory under UTGST Act)
            case "97", "OTHER TERRITORY" -> "97";
            default -> clean;
        };
    }

    /**
     * Resolves and normalizes the current physical delivery jurisdiction code for an address.
     * Unlike statutory GSTIN registration codes (which retain historical identity such as 25 or 28),
     * physical deliveries in India today must be directed to active geographical jurisdictions:
     * - Deliveries referencing legacy code 25 (Daman and Diu) resolve to current unified UT 26.
     * - Deliveries referencing legacy code 28 (undivided Andhra Pradesh) resolve to active 37 (Andhra Pradesh)
     *   or 36 (Telangana) based on the postal PIN prefix.
     */
    public static String normalizeDeliveryStateCode(String input, String pincode) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String clean = input.trim().toUpperCase();
        if ("25".equals(clean) || "DD".equals(clean) || "DAMAN".equals(clean) || "DIU".equals(clean)
                || "DAMAN AND DIU".equals(clean) || "DAMAN & DIU".equals(clean)) {
            return "26"; // Current unified UT of Dadra & Nagar Haveli and Daman & Diu
        }
        if ("28".equals(clean)) {
            // Bifurcated under Act 6 of 2014: Zone 5 prefix 50 is Telangana (36); prefixes 51-53 are Andhra Pradesh (37)
            if (pincode != null && pincode.trim().startsWith("50")) {
                return "36"; // Telangana
            }
            return "37"; // Andhra Pradesh
        }
        return normalizeStateCode(input);
    }

    /**
     * Returns true if the code is one of the 39 recognized Indian GST state/UT codes.
     */
    public static boolean isRecognizedGstStateCode(String stateCode) {
        return stateCode != null && RECOGNIZED_GST_STATE_CODES.containsKey(stateCode);
    }

    /**
     * Returns true if the state code represents an eligible physical civilian delivery jurisdiction.
     * Code 97 ("Other Territory") is a statutory residuary jurisdiction under Section 2(81) of the CGST Act,
     * 2017 and Section 2(8)(f) of the UTGST Act, 2017; it does not possess a civilian postal delivery network
     * or civilian PIN codes, and is strictly ineligible for physical civilian goods delivery.
     */
    public static boolean isEligiblePhysicalDeliveryJurisdiction(String stateCode) {
        return isRecognizedGstStateCode(stateCode) && !"97".equals(stateCode) && !"99".equals(stateCode);
    }

    /**
     * Returns true if a given 2-digit PIN prefix is inherently ambiguous across multiple jurisdictions.
     */
    public static boolean isAmbiguousPrefix(String prefix2) {
        return prefix2 != null && AMBIGUOUS_PREFIX_MAP.containsKey(prefix2);
    }

    /**
     * Returns the candidate GST state codes for an ambiguous prefix.
     */
    public static Set<String> getCandidateStatesForPrefix(String prefix2) {
        if (prefix2 == null) {
            return Collections.emptySet();
        }
        return AMBIGUOUS_PREFIX_MAP.getOrDefault(prefix2, Collections.emptySet());
    }

    /**
     * Resolves a unique state code from a PIN code ONLY when the prefix or PIN is completely unambiguous.
     * Returns null if the PIN is invalid, unrecognized, or ambiguous across multiple jurisdictions.
     */
    public static String resolveUniqueStateCodeFromPincode(String pincode) {
        if (pincode == null) {
            return null;
        }
        String p = pincode.trim();
        if (!p.matches("^[1-8][0-9]{5}$")) {
            return null;
        }
        // Precise check for verified Diu PIN codes
        if (DIU_PINCODES.contains(p)) {
            return "26"; // Dadra and Nagar Haveli and Daman and Diu
        }
        String prefix2 = p.substring(0, 2);
        return UNAMBIGUOUS_PREFIX_MAP.get(prefix2);
    }

    /**
     * Cross-checks whether a PIN code is structurally compatible with a declared GST state code.
     * Works for both unambiguous, specific enclave exceptions, and ambiguous prefixes.
     */
    public static boolean isPincodeCompatibleWithState(String pincode, String stateCode) {
        if (pincode == null || stateCode == null) {
            return false;
        }
        String p = pincode.trim();
        if (!p.matches("^[1-8][0-9]{5}$")) {
            return false;
        }
        String normalized = normalizeDeliveryStateCode(stateCode, p);
        if (!isEligiblePhysicalDeliveryJurisdiction(normalized)) {
            return false;
        }

        // Precise check for Diu postal PINs
        if (DIU_PINCODES.contains(p)) {
            return "26".equals(normalized);
        }

        String prefix2 = p.substring(0, 2);

        // If prefix is 36 and not in DIU_PINCODES, it is strictly Gujarat (24) and never Diu (26)
        if ("36".equals(prefix2)) {
            return "24".equals(normalized);
        }

        // 1. Check Unambiguous Map
        String uniqueState = UNAMBIGUOUS_PREFIX_MAP.get(prefix2);
        if (uniqueState != null) {
            return uniqueState.equals(normalized);
        }

        // 2. Check Ambiguous Map
        Set<String> candidates = AMBIGUOUS_PREFIX_MAP.get(prefix2);
        if (candidates != null) {
            return candidates.contains(normalized);
        }

        return false;
    }

    /**
     * Authoritative delivery-state validation & postal routing cross-check.
     *
     * Invariants:
     * 1. Validates PIN format (6 digits, civil zones 1-8).
     * 2. Rejects Army Postal Service (prefix 90-99, Zone 9 e.g. 56 APO, 99 APO) as ineligible for civil commercial delivery.
     *    Note: Civilian prefix 56 (560001-569999) is in Karnataka (Zone 5) and is completely valid.
     * 3. For Diu specific PIN codes (362520, 362540, 362570):
     *    - Verifies compatibility exclusively with Dadra & Nagar Haveli and Daman & Diu (state code 26).
     *    - Rejects ordinary Gujarat declarations with 400 Bad Request.
     * 4. For ordinary prefix 36 PIN codes (e.g. 360001, 361001, 362001, 364001):
     *    - Verifies compatibility exclusively with Gujarat (state code 24).
     *    - Rejects false Diu declarations with 400 Bad Request.
     * 5. For general unambiguous PIN prefixes:
     *    - If state code supplied: verifies match. Mismatch throws 400 Bad Request.
     *    - If state code omitted: safely derives the unique 1-to-1 mapped state code.
     * 6. For ambiguous PIN prefixes:
     *    - NEVER silently derives an uncertain state code. If omitted, throws 400 Bad Request.
     *    - If state code supplied: cross-checks candidate set. Mismatch throws 400 Bad Request.
     * 7. For unrecognized PIN prefixes:
     *    - Rejects omitted state codes with 400 Bad Request.
     *    - Validates supplied state against recognized GST codes.
     */
    public static String validateAndVerifyDeliveryState(String submittedStateCode, String pincode) {
        if (pincode == null || pincode.isBlank()) {
            throw new BadRequestException("Delivery pincode is mandatory and cannot be blank");
        }

        String cleanPincode = pincode.trim();

        // Check for Army Postal Service / Field Post Office (APS / FPO)
        // Under India Post organization, Zone 9 is reserved exclusively for the military Army Postal Service.
        // Central Base Post Offices: 1 CBPO (56 APO, PIN series 90xxxx / 900056) and 2 CBPO (99 APO, PIN series 99xxxx / 900099).
        // Civilian prefix 56 (560001-569999) is in Karnataka (Zone 5) and is valid civilian mail.
        if (cleanPincode.matches("^9[0-9]{5}$")) {
            throw new BadRequestException("Delivery pincode '" + cleanPincode +
                    "' belongs to Army Postal Service (APS/FPO) Zone 9 (including 56 APO / 99 APO), which is not an eligible commercial delivery jurisdiction");
        }

        // Validate 6-digit civil PIN format (Zones 1 to 8)
        if (!cleanPincode.matches("^[1-8][0-9]{5}$")) {
            throw new BadRequestException("Delivery pincode must be a valid 6-digit Indian postal code (100000-899999)");
        }

        String prefix2 = cleanPincode.substring(0, 2);

        // Pre-validate submitted state if present
        if (submittedStateCode != null && !submittedStateCode.isBlank()) {
            String rawNormalized = normalizeStateCode(submittedStateCode);
            if (!isRecognizedGstStateCode(rawNormalized)) {
                throw new BadRequestException("Unknown GST state code: '" + submittedStateCode +
                        "' is not a recognized Indian GST state code.");
            }
            if ("97".equals(rawNormalized) || "99".equals(rawNormalized)) {
                throw new BadRequestException("GST state code '" + rawNormalized + "' (" +
                        RECOGNIZED_GST_STATE_CODES.getOrDefault(rawNormalized, "Special Jurisdiction") +
                        ") is a residuary statutory jurisdiction under Section 2(81) of the CGST Act, 2017 and is not an eligible physical delivery jurisdiction.");
            }
        }

        String normalizedDelivery = normalizeDeliveryStateCode(submittedStateCode, cleanPincode);

        // Case A1: Precise Diu PIN Codes (362520, 362540, 362570) under Gujarat circle
        if (DIU_PINCODES.contains(cleanPincode)) {
            String diuState = "26"; // Dadra and Nagar Haveli and Daman and Diu
            if (submittedStateCode == null || submittedStateCode.isBlank()) {
                log.info("Delivery state derived for Diu PIN {}: 26 (Dadra and Nagar Haveli and Daman and Diu)", cleanPincode);
                return diuState;
            }
            if (!diuState.equals(normalizedDelivery)) {
                throw new BadRequestException("Delivery state and pincode mismatch: Pincode '" + cleanPincode +
                        "' belongs to Diu (Dadra and Nagar Haveli and Daman and Diu, state code 26), but state code '" +
                        submittedStateCode + "' was submitted.");
            }
            return diuState;
        }

        // Case A2: Saurashtra / Gujarat Prefix 36 (non-Diu)
        if ("36".equals(prefix2)) {
            String gujaratState = "24";
            if (submittedStateCode == null || submittedStateCode.isBlank()) {
                log.info("Delivery state derived from postal PIN prefix 36: 36 -> 24 (Gujarat)");
                return gujaratState;
            }
            if (!gujaratState.equals(normalizedDelivery)) {
                throw new BadRequestException("Delivery state and pincode mismatch: Pincode '" + cleanPincode +
                        "' belongs to Gujarat (state code 24) and cannot be declared for Diu (state code 26) or other states (submitted '" +
                        submittedStateCode + "').");
            }
            return gujaratState;
        }

        // Case A3: General Unambiguous Prefix
        if (UNAMBIGUOUS_PREFIX_MAP.containsKey(prefix2)) {
            String expectedState = UNAMBIGUOUS_PREFIX_MAP.get(prefix2);
            if (submittedStateCode == null || submittedStateCode.isBlank()) {
                log.info("Delivery state derived from unambiguous postal PIN prefix: {} -> {} ({})",
                        prefix2, expectedState, RECOGNIZED_GST_STATE_CODES.get(expectedState));
                return expectedState;
            }

            if (!expectedState.equals(normalizedDelivery)) {
                String expectedName = RECOGNIZED_GST_STATE_CODES.get(expectedState);
                String submittedName = RECOGNIZED_GST_STATE_CODES.get(normalizedDelivery);
                throw new BadRequestException("Delivery state and pincode mismatch: Pincode '" + cleanPincode +
                        "' belongs to " + expectedName + " (state code " + expectedState + "), but state code '" +
                        submittedStateCode + "' (" + (submittedName != null ? submittedName : "unknown") + ") was submitted.");
            }
            return normalizedDelivery;
        }

        // Case B: Ambiguous Prefix
        if (AMBIGUOUS_PREFIX_MAP.containsKey(prefix2)) {
            Set<String> candidates = AMBIGUOUS_PREFIX_MAP.get(prefix2);
            String candidateNames = candidates.stream()
                    .map(c -> c + " [" + RECOGNIZED_GST_STATE_CODES.getOrDefault(c, "Unknown") + "]")
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");

            if (submittedStateCode == null || submittedStateCode.isBlank()) {
                throw new BadRequestException("Ambiguous postal PIN prefix: Pincode '" + cleanPincode +
                        "' spans multiple jurisdictions (" + candidateNames +
                        "). An explicit delivery state code is required and cannot be silently derived.");
            }

            if (!candidates.contains(normalizedDelivery)) {
                throw new BadRequestException("Delivery state and pincode mismatch: Pincode '" + cleanPincode +
                        "' is located in " + candidateNames + ", but state code '" + submittedStateCode + "' was submitted.");
            }

            log.info("Delivery state verified for ambiguous postal PIN prefix {}: declared state {} ({}) is a valid candidate",
                    prefix2, normalizedDelivery, RECOGNIZED_GST_STATE_CODES.get(normalizedDelivery));
            return normalizedDelivery;
        }

        // Case C: Unmapped Civil Prefix
        if (submittedStateCode == null || submittedStateCode.isBlank()) {
            throw new BadRequestException("Missing delivery state: Unrecognized PIN prefix '" + prefix2 +
                    "'. Cannot resolve delivery state without an explicit declaration.");
        }

        log.warn("User-declared delivery state {} accepted with unmapped PIN prefix {}", normalizedDelivery, prefix2);
        return normalizedDelivery;
    }
}
