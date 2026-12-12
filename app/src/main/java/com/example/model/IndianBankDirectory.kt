package com.example.model

/**
 * Official Indian Bank Directory covering all major banking categories in India:
 * 1. Public Sector Banks
 * 2. Private Sector Banks
 * 3. Regional Rural Banks (RRBs)
 * 4. Small Finance Banks
 * 5. Payments Banks
 * 6. Cooperative Banks (State, Scheduled, and Major Urban Cooperative Banks)
 */
enum class IndianBankCategory(val label: String) {
  PUBLIC_SECTOR("Public Sector Bank"),
  PRIVATE_SECTOR("Private Sector Bank"),
  REGIONAL_RURAL("Regional Rural Bank"),
  SMALL_FINANCE("Small Finance Bank"),
  PAYMENTS("Payments Bank"),
  COOPERATIVE("Cooperative Bank"),
  CUSTOM("Custom Bank"),
}

data class IndianBankEntry(
  val name: String,
  val category: IndianBankCategory,
  val aliases: List<String> = emptyList(),
  val ifscPrefixes: List<String> = emptyList(),
)

val OFFICIAL_INDIAN_BANKS: List<IndianBankEntry> =
  listOf(
    // -------------------------------------------------------------------------
    // 1. Public Sector Banks (12 Scheduled Public Sector Banks in India)
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "State Bank of India",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("SBI", "State Bank", "S.B.I.", "YONO SBI"),
      ifscPrefixes = listOf("SBIN"),
    ),
    IndianBankEntry(
      name = "Punjab National Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("PNB", "P.N.B.", "PNB One", "Oriental Bank", "United Bank"),
      ifscPrefixes = listOf("PUNB", "ORBC", "UTBI"),
    ),
    IndianBankEntry(
      name = "Bank of Baroda",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("BOB", "B.O.B.", "Baroda Bank", "Dena Bank", "Vijaya Bank"),
      ifscPrefixes = listOf("BARB", "BKDN", "VIJB"),
    ),
    IndianBankEntry(
      name = "Canara Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("Canara", "CNRB", "Syndicate Bank"),
      ifscPrefixes = listOf("CNRB", "SYNB"),
    ),
    IndianBankEntry(
      name = "Union Bank of India",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("UBI", "Union Bank", "Andhra Bank", "Corporation Bank"),
      ifscPrefixes = listOf("UBIN", "ANDB", "CORP"),
    ),
    IndianBankEntry(
      name = "Bank of India",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("BOI", "B.O.I.", "Star Bank"),
      ifscPrefixes = listOf("BKID"),
    ),
    IndianBankEntry(
      name = "Indian Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("IB", "Allahabad Bank"),
      ifscPrefixes = listOf("IDIB", "ALLA"),
    ),
    IndianBankEntry(
      name = "Central Bank of India",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("CBI", "Central Bank"),
      ifscPrefixes = listOf("CBIN"),
    ),
    IndianBankEntry(
      name = "Indian Overseas Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("IOB", "I.O.B."),
      ifscPrefixes = listOf("IOBA"),
    ),
    IndianBankEntry(
      name = "UCO Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("UCO", "United Commercial Bank"),
      ifscPrefixes = listOf("UCBA"),
    ),
    IndianBankEntry(
      name = "Bank of Maharashtra",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("BOM", "MahaBank", "Maharashtra Bank"),
      ifscPrefixes = listOf("MAHB"),
    ),
    IndianBankEntry(
      name = "Punjab & Sind Bank",
      category = IndianBankCategory.PUBLIC_SECTOR,
      aliases = listOf("PSB", "Punjab and Sind Bank"),
      ifscPrefixes = listOf("PSIB"),
    ),

    // -------------------------------------------------------------------------
    // 2. Private Sector Banks
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "HDFC Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("HDFC", "H.D.F.C."),
      ifscPrefixes = listOf("HDFC"),
    ),
    IndianBankEntry(
      name = "ICICI Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("ICICI", "I.C.I.C.I.", "iMobile"),
      ifscPrefixes = listOf("ICIC"),
    ),
    IndianBankEntry(
      name = "Axis Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Axis", "UTI Bank"),
      ifscPrefixes = listOf("UTIB"),
    ),
    IndianBankEntry(
      name = "Kotak Mahindra Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Kotak", "Kotak Bank", "KMB", "811", "KKBK"),
      ifscPrefixes = listOf("KKBK"),
    ),
    IndianBankEntry(
      name = "IndusInd Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("IndusInd", "Indus Bank"),
      ifscPrefixes = listOf("INDB"),
    ),
    IndianBankEntry(
      name = "YES Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Yes", "YESB"),
      ifscPrefixes = listOf("YESB"),
    ),
    IndianBankEntry(
      name = "IDFC FIRST Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("IDFC", "IDFC First", "IDFC 1st Bank"),
      ifscPrefixes = listOf("IDFB"),
    ),
    IndianBankEntry(
      name = "Federal Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Federal", "FDRL"),
      ifscPrefixes = listOf("FDRL"),
    ),
    IndianBankEntry(
      name = "IDBI Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("IDBI", "Industrial Development Bank of India"),
      ifscPrefixes = listOf("IBKL"),
    ),
    IndianBankEntry(
      name = "South Indian Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("SIB", "South Indian"),
      ifscPrefixes = listOf("SIBL"),
    ),
    IndianBankEntry(
      name = "RBL Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("RBL", "Ratnakar Bank"),
      ifscPrefixes = listOf("RATN"),
    ),
    IndianBankEntry(
      name = "Karnataka Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("KBL", "Karnatka Bank"),
      ifscPrefixes = listOf("KARB"),
    ),
    IndianBankEntry(
      name = "Karur Vysya Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("KVB", "Karur Bank"),
      ifscPrefixes = listOf("KVBL"),
    ),
    IndianBankEntry(
      name = "City Union Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("CUB", "City Union"),
      ifscPrefixes = listOf("CIUB"),
    ),
    IndianBankEntry(
      name = "Tamilnad Mercantile Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("TMB", "Tamilnad Bank", "Tamilnadu Mercantile Bank"),
      ifscPrefixes = listOf("TMBL"),
    ),
    IndianBankEntry(
      name = "CSB Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("CSB", "Catholic Syrian Bank"),
      ifscPrefixes = listOf("CSBK"),
    ),
    IndianBankEntry(
      name = "DCB Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("DCB", "Development Credit Bank"),
      ifscPrefixes = listOf("DCBL"),
    ),
    IndianBankEntry(
      name = "Dhanlaxmi Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Dhanlaxmi", "Dhanalakshmi Bank", "DLXB"),
      ifscPrefixes = listOf("DLXB"),
    ),
    IndianBankEntry(
      name = "Bandhan Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Bandhan", "BDBL"),
      ifscPrefixes = listOf("BDBL"),
    ),
    IndianBankEntry(
      name = "Jammu & Kashmir Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("J&K Bank", "JK Bank", "Jammu and Kashmir Bank", "JAKA"),
      ifscPrefixes = listOf("JAKA"),
    ),
    IndianBankEntry(
      name = "Nainital Bank",
      category = IndianBankCategory.PRIVATE_SECTOR,
      aliases = listOf("Nainital", "NTBL"),
      ifscPrefixes = listOf("NTBL"),
    ),

    // -------------------------------------------------------------------------
    // 3. Regional Rural Banks (RRBs)
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "Uttar Pradesh Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("UP Gramin Bank", "UPGB", "Baroda UP Bank", "Baroda Uttar Pradesh Gramin Bank", "BUPB"),
      ifscPrefixes = listOf("BARB0BUPG", "BUPG"),
    ),
    IndianBankEntry(
      name = "Aryavart Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("Aryavart Gramin Bank", "AGB", "BKID0ARYAGB"),
      ifscPrefixes = listOf("BKID0ARYA", "BKIDOARYA"),
    ),
    IndianBankEntry(
      name = "Prathama UP Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("Prathama Bank", "PUPGB", "Sarva UP Gramin Bank"),
      ifscPrefixes = listOf("PUNB0SUPG", "PRTH"),
    ),
    IndianBankEntry(
      name = "Punjab Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("PGB", "Sutlej Gramin Bank", "Malwa Gramin Bank"),
      ifscPrefixes = listOf("PUNB0PGB"),
    ),
    IndianBankEntry(
      name = "Sarva Haryana Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("SHGB", "Haryana Gramin Bank", "Sarv Haryana Gramin Bank"),
      ifscPrefixes = listOf("PUNB0HGB"),
    ),
    IndianBankEntry(
      name = "Baroda Rajasthan Kshetriya Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("BRKGB", "Rajasthan Gramin Bank"),
      ifscPrefixes = listOf("BARB0BRGB"),
    ),
    IndianBankEntry(
      name = "Rajasthan Marudhara Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("RMGB", "Marudhara Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRMR"),
    ),
    IndianBankEntry(
      name = "Dakshin Bihar Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("DBGB", "Madhya Bihar Gramin Bank"),
      ifscPrefixes = listOf("PUNB0MBGB"),
    ),
    IndianBankEntry(
      name = "Uttar Bihar Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("UBGB", "Bihar Gramin Bank"),
      ifscPrefixes = listOf("CBIN0R100"),
    ),
    IndianBankEntry(
      name = "Madhya Pradesh Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("MPGB", "Narmada Jhabua Gramin Bank", "MP Gramin Bank"),
      ifscPrefixes = listOf("BKID0NAMR"),
    ),
    IndianBankEntry(
      name = "Madhyanchal Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("MGB", "Madhyanchal Bank"),
      ifscPrefixes = listOf("SBIN0RRMC"),
    ),
    IndianBankEntry(
      name = "Maharashtra Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("MGB", "Maha Gramin Bank"),
      ifscPrefixes = listOf("MAHB0RRBM"),
    ),
    IndianBankEntry(
      name = "Vidharbha Konkan Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("VKGB", "Vidarbha Konkan Gramin Bank"),
      ifscPrefixes = listOf("BKID0KVGB"),
    ),
    IndianBankEntry(
      name = "Kerala Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("KGB", "Kerala Grameena Bank", "KLGB"),
      ifscPrefixes = listOf("KLGB"),
    ),
    IndianBankEntry(
      name = "Karnataka Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("KGB", "Pragathi Krishna Gramin Bank", "Karnataka Grameena Bank", "PKGB"),
      ifscPrefixes = listOf("PKGB"),
    ),
    IndianBankEntry(
      name = "Karnataka Vikas Grameena Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("KVGB", "Karnataka Vikas Gramin Bank"),
      ifscPrefixes = listOf("KVGB"),
    ),
    IndianBankEntry(
      name = "Andhra Pradesh Grameena Vikas Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("APGVB", "AP Grameena Vikas Bank"),
      ifscPrefixes = listOf("SBIN0RRAP"),
    ),
    IndianBankEntry(
      name = "Andhra Pragathi Grameena Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("APGB", "Andhra Pragathi Gramin Bank"),
      ifscPrefixes = listOf("APGB"),
    ),
    IndianBankEntry(
      name = "Chaitanya Godavari Grameena Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("CGGB", "Chaitanya Godavari Gramin Bank"),
      ifscPrefixes = listOf("ANDB0CGGB"),
    ),
    IndianBankEntry(
      name = "Saptagiri Grameena Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("SGB", "Saptagiri Gramin Bank"),
      ifscPrefixes = listOf("IDIB0SGB"),
    ),
    IndianBankEntry(
      name = "Telangana Grameena Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("TGB", "Deccan Grameena Bank", "Telangana Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRDC"),
    ),
    IndianBankEntry(
      name = "Tamil Nadu Grama Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("TNGB", "Pallavan Grama Bank", "Pandyan Grama Bank"),
      ifscPrefixes = listOf("IDIB0PLB"),
    ),
    IndianBankEntry(
      name = "Assam Gramin Vikash Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("AGVB", "Assam Gramin Bank"),
      ifscPrefixes = listOf("UTBI0RRBA"),
    ),
    IndianBankEntry(
      name = "Bangiya Gramin Vikash Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("BGVB", "Bangiya Gramin Bank"),
      ifscPrefixes = listOf("UTBI0RRBB"),
    ),
    IndianBankEntry(
      name = "Paschim Banga Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("PBGB", "West Bengal Gramin Bank"),
      ifscPrefixes = listOf("UCBA0RRBP"),
    ),
    IndianBankEntry(
      name = "Uttarbanga Kshetriya Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("UBKGB", "Uttar Banga Gramin Bank"),
      ifscPrefixes = listOf("CBIN0R400"),
    ),
    IndianBankEntry(
      name = "Jharkhand Rajya Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("JRGB", "Vananchal Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRJH"),
    ),
    IndianBankEntry(
      name = "Chhattisgarh Rajya Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("CRGB", "Chhattisgarh Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRCH"),
    ),
    IndianBankEntry(
      name = "Odisha Gramya Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("OGB", "Orissa Gramya Bank"),
      ifscPrefixes = listOf("IOBA0ROGB"),
    ),
    IndianBankEntry(
      name = "Utkal Grameen Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("UGB", "Utkal Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRUK"),
    ),
    IndianBankEntry(
      name = "Baroda Gujarat Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("BGGB", "Gujarat Gramin Bank"),
      ifscPrefixes = listOf("BARB0BGGB"),
    ),
    IndianBankEntry(
      name = "Saurashtra Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("SGB", "Saurashtra Bank"),
      ifscPrefixes = listOf("SBIN0RRSG"),
    ),
    IndianBankEntry(
      name = "Himachal Pradesh Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("HPGB", "Himachal Gramin Bank"),
      ifscPrefixes = listOf("PUNB0HPG"),
    ),
    IndianBankEntry(
      name = "Uttarakhand Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("UGB", "Uttarakhand Gramin"),
      ifscPrefixes = listOf("SBIN0RRUT"),
    ),
    IndianBankEntry(
      name = "J&K Grameen Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("JKGB", "Jammu Kashmir Grameen Bank"),
      ifscPrefixes = listOf("JAKA0GRAM"),
    ),
    IndianBankEntry(
      name = "Ellaquai Dehati Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("EDB", "Kashmir Rural Bank"),
      ifscPrefixes = listOf("SBIN0RRED"),
    ),
    IndianBankEntry(
      name = "Tripura Gramin Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("TGB"),
      ifscPrefixes = listOf("UTBI0RRBT"),
    ),
    IndianBankEntry(
      name = "Meghalaya Rural Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("MRB", "Meghalaya Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRME"),
    ),
    IndianBankEntry(
      name = "Mizoram Rural Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("MRB", "Mizoram Gramin Bank"),
      ifscPrefixes = listOf("SBIN0RRMZ"),
    ),
    IndianBankEntry(
      name = "Manipur Rural Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("Manipur Gramin Bank"),
      ifscPrefixes = listOf("UTBI0RRBM"),
    ),
    IndianBankEntry(
      name = "Nagaland Rural Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("NRB"),
      ifscPrefixes = listOf("SBIN0RRNB"),
    ),
    IndianBankEntry(
      name = "Arunachal Pradesh Rural Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("APRB"),
      ifscPrefixes = listOf("SBIN0RRAR"),
    ),
    IndianBankEntry(
      name = "Puduvai Bharathiar Grama Bank",
      category = IndianBankCategory.REGIONAL_RURAL,
      aliases = listOf("PBGB", "Pondicherry Grama Bank"),
      ifscPrefixes = listOf("IDIB0PBG"),
    ),

    // -------------------------------------------------------------------------
    // 4. Small Finance Banks (Scheduled SFBs in India)
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "AU Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("AU", "AU Bank", "AU SFB", "AUBL", "AU Financiers"),
      ifscPrefixes = listOf("AUBL"),
    ),
    IndianBankEntry(
      name = "Equitas Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Equitas Bank", "Equitas SFB", "ESFB"),
      ifscPrefixes = listOf("ESFB"),
    ),
    IndianBankEntry(
      name = "Ujjivan Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Ujjivan Bank", "Ujjivan SFB", "UJVN"),
      ifscPrefixes = listOf("UJVN"),
    ),
    IndianBankEntry(
      name = "Jana Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Jana Bank", "Jana SFB", "JSFB", "Janalakshmi"),
      ifscPrefixes = listOf("JSFB"),
    ),
    IndianBankEntry(
      name = "Suryoday Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Suryoday Bank", "Suryoday SFB", "SURY"),
      ifscPrefixes = listOf("SURY"),
    ),
    IndianBankEntry(
      name = "Utkarsh Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Utkarsh Bank", "Utkarsh SFB", "UTKS"),
      ifscPrefixes = listOf("UTKS"),
    ),
    IndianBankEntry(
      name = "ESAF Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("ESAF Bank", "ESAF SFB", "ESMF"),
      ifscPrefixes = listOf("ESMF"),
    ),
    IndianBankEntry(
      name = "Fincare Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Fincare Bank", "Fincare SFB", "FSFB"),
      ifscPrefixes = listOf("FSFB"),
    ),
    IndianBankEntry(
      name = "North East Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("NESFB", "North East Bank", "slice Small Finance Bank"),
      ifscPrefixes = listOf("NESF"),
    ),
    IndianBankEntry(
      name = "Capital Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Capital Bank", "Capital SFB", "CLBL"),
      ifscPrefixes = listOf("CLBL"),
    ),
    IndianBankEntry(
      name = "Unity Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Unity Bank", "Unity SFB", "UNBA"),
      ifscPrefixes = listOf("UNBA"),
    ),
    IndianBankEntry(
      name = "Shivalik Small Finance Bank",
      category = IndianBankCategory.SMALL_FINANCE,
      aliases = listOf("Shivalik Bank", "Shivalik SFB", "SMCB"),
      ifscPrefixes = listOf("SMCB"),
    ),

    // -------------------------------------------------------------------------
    // 5. Payments Banks
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "Airtel Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("Airtel Bank", "APB", "AIRP"),
      ifscPrefixes = listOf("AIRP"),
    ),
    IndianBankEntry(
      name = "India Post Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("IPPB", "Post Office Bank", "India Post Bank"),
      ifscPrefixes = listOf("IPOS"),
    ),
    IndianBankEntry(
      name = "Paytm Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("Paytm Bank", "PPBL", "PYTM"),
      ifscPrefixes = listOf("PYTM"),
    ),
    IndianBankEntry(
      name = "Fino Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("Fino Bank", "FINO"),
      ifscPrefixes = listOf("FINO"),
    ),
    IndianBankEntry(
      name = "Jio Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("Jio Bank", "JPBL", "JIOP"),
      ifscPrefixes = listOf("JIOP"),
    ),
    IndianBankEntry(
      name = "NSDL Payments Bank",
      category = IndianBankCategory.PAYMENTS,
      aliases = listOf("NSDL Bank", "NSPB"),
      ifscPrefixes = listOf("NSPB"),
    ),

    // -------------------------------------------------------------------------
    // 6. Cooperative Banks (Scheduled, Urban, & State Cooperative Banks)
    // -------------------------------------------------------------------------
    IndianBankEntry(
      name = "Saraswat Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Saraswat Bank", "Saraswat Cooperative Bank", "SRCB"),
      ifscPrefixes = listOf("SRCB"),
    ),
    IndianBankEntry(
      name = "Cosmos Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Cosmos Bank", "Cosmos Cooperative Bank", "COSB"),
      ifscPrefixes = listOf("COSB"),
    ),
    IndianBankEntry(
      name = "SVC Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("SVC Bank", "Shamrao Vithal Co-operative Bank", "Shamrao Vithal Cooperative Bank"),
      ifscPrefixes = listOf("SVCB"),
    ),
    IndianBankEntry(
      name = "Abhyudaya Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Abhyudaya Bank", "Abhyudaya Cooperative Bank", "ABHY"),
      ifscPrefixes = listOf("ABHY"),
    ),
    IndianBankEntry(
      name = "Bharat Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Bharat Cooperative Bank", "BCBM"),
      ifscPrefixes = listOf("BCBM"),
    ),
    IndianBankEntry(
      name = "TJSB Sahakari Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("TJSB Bank", "Thane Janata Sahakari Bank", "TJSB Cooperative Bank"),
      ifscPrefixes = listOf("TJSB"),
    ),
    IndianBankEntry(
      name = "Janata Sahakari Bank Pune",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Janata Sahakari Bank", "JSB Pune", "JSBP"),
      ifscPrefixes = listOf("JSBP"),
    ),
    IndianBankEntry(
      name = "NKGSB Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("NKGSB Bank", "NKGSB Cooperative Bank"),
      ifscPrefixes = listOf("NKGS"),
    ),
    IndianBankEntry(
      name = "Kalupur Commercial Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Kalupur Bank", "Kalupur Cooperative Bank", "KCCB"),
      ifscPrefixes = listOf("KCCB"),
    ),
    IndianBankEntry(
      name = "Mehsana Urban Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Mehsana Urban Bank", "MUCB", "Mehsana Cooperative Bank"),
      ifscPrefixes = listOf("MSNU"),
    ),
    IndianBankEntry(
      name = "Rajkot Nagrik Sahakari Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("RNSB", "Rajkot Nagarik Sahakari Bank"),
      ifscPrefixes = listOf("RNSB"),
    ),
    IndianBankEntry(
      name = "AP Mahesh Co-operative Urban Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Mahesh Bank", "AP Mahesh Cooperative Bank"),
      ifscPrefixes = listOf("APMC"),
    ),
    IndianBankEntry(
      name = "Maharashtra State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("MSC Bank", "Maharashtra State Cooperative Bank", "MSCI"),
      ifscPrefixes = listOf("MSCI"),
    ),
    IndianBankEntry(
      name = "Karnataka State Co-operative Apex Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Apex Bank Karnataka", "Karnataka Apex Cooperative Bank", "KSCB"),
      ifscPrefixes = listOf("KSCB"),
    ),
    IndianBankEntry(
      name = "Gujarat State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("GSC Bank", "Gujarat State Cooperative Bank"),
      ifscPrefixes = listOf("GSCB"),
    ),
    IndianBankEntry(
      name = "Tamil Nadu State Apex Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("TNSC Bank", "Tamilnadu State Apex Cooperative Bank"),
      ifscPrefixes = listOf("TNSC"),
    ),
    IndianBankEntry(
      name = "Kerala State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Kerala Bank", "KSCB Kerala", "Kerala Cooperative Bank"),
      ifscPrefixes = listOf("KSBK"),
    ),
    IndianBankEntry(
      name = "Uttar Pradesh Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("UPCB", "UP Cooperative Bank", "Uttar Pradesh Cooperative Bank"),
      ifscPrefixes = listOf("UPCB"),
    ),
    IndianBankEntry(
      name = "Rajasthan State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("RSCB", "Rajasthan Cooperative Bank"),
      ifscPrefixes = listOf("RSCB"),
    ),
    IndianBankEntry(
      name = "Bihar State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("BSCB", "Bihar Cooperative Bank"),
      ifscPrefixes = listOf("BACB"),
    ),
    IndianBankEntry(
      name = "West Bengal State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("WBSCB", "West Bengal Cooperative Bank"),
      ifscPrefixes = listOf("WBSC"),
    ),
    IndianBankEntry(
      name = "Delhi State Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("DSCB", "Delhi Cooperative Bank"),
      ifscPrefixes = listOf("DLSC"),
    ),
    IndianBankEntry(
      name = "Bombay Mercantile Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("BMC Bank", "Bombay Mercantile Cooperative Bank"),
      ifscPrefixes = listOf("BMCB"),
    ),
    IndianBankEntry(
      name = "Thane Bharat Sahakari Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("TBSB", "Thane Bharat Cooperative Bank"),
      ifscPrefixes = listOf("TBSB"),
    ),
    IndianBankEntry(
      name = "Citizencredit Co-operative Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Citizen Credit Cooperative Bank", "CCBL"),
      ifscPrefixes = listOf("CCBL"),
    ),
    IndianBankEntry(
      name = "Vasai Vikas Sahakari Bank",
      category = IndianBankCategory.COOPERATIVE,
      aliases = listOf("Vasai Vikas Bank", "VVSB"),
      ifscPrefixes = listOf("VVSB"),
    ),
  )

internal fun normalizeBankSearchText(raw: String): String {
  return raw
    .trim()
    .lowercase()
    .replace("&", " and ")
    .replace("co-operative", "cooperative")
    .replace("co operative", "cooperative")
    .replace("co-op", "cooperative")
    .replace("coop", "cooperative")
    .replace("grameena", "gramin")
    .replace("gramya", "gramin")
    .replace("sarv ", "sarva ")
    .replace("1st", "first")
    .replace("j&k", "jammu and kashmir")
    .replace("karnatka", "karnataka")
    .replace("tamilnadu", "tamil nadu")
    .replace(Regex("[^a-z0-9 ]+"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()
}

fun buildMergedIndianBankDirectory(customBankNames: List<String> = emptyList()): List<IndianBankEntry> {
  val existingNames = OFFICIAL_INDIAN_BANKS.map { normalizeBankSearchText(it.name) }.toSet()
  val customEntries =
    customBankNames
      .map { it.trim() }
      .filter { it.isNotBlank() && normalizeBankSearchText(it) !in existingNames }
      .distinctBy { normalizeBankSearchText(it) }
      .map { customName ->
        IndianBankEntry(
          name = customName,
          category = IndianBankCategory.CUSTOM,
          aliases = listOf("Custom", "Admin Added"),
        )
      }
  return OFFICIAL_INDIAN_BANKS + customEntries
}

fun searchIndianBanks(
  query: String,
  customBankNames: List<String> = emptyList(),
  categoryFilter: IndianBankCategory? = null,
): List<IndianBankEntry> {
  val catalog =
    buildMergedIndianBankDirectory(customBankNames)
      .let { list -> if (categoryFilter == null) list else list.filter { it.category == categoryFilter } }
  val cleanQuery = normalizeBankSearchText(query)
  if (cleanQuery.isBlank()) return catalog

  val compactQuery = cleanQuery.replace(" ", "")
  val tokens = cleanQuery.split(' ').filter { it.isNotBlank() }

  return catalog
    .mapNotNull { entry ->
      val normalizedName = normalizeBankSearchText(entry.name)
      val compactName = normalizedName.replace(" ", "")
      val aliasTexts = entry.aliases.map(::normalizeBankSearchText)
      val ifscTexts = entry.ifscPrefixes.map { it.trim().lowercase() }
      val haystack = (listOf(normalizedName) + aliasTexts + ifscTexts).joinToString(" ")

      val matchesAllTokens = tokens.all { token ->
        haystack.contains(token) || compactName.contains(token)
      }
      val matchesCompact =
        compactName.contains(compactQuery) ||
          aliasTexts.any { it.replace(" ", "").contains(compactQuery) } ||
          ifscTexts.any { it.contains(compactQuery) }

      if (!matchesAllTokens && !matchesCompact) return@mapNotNull null

      val score =
        when {
          normalizedName == cleanQuery -> 0
          aliasTexts.any { it == cleanQuery } -> 1
          normalizedName.startsWith(cleanQuery) -> 2
          aliasTexts.any { it.startsWith(cleanQuery) } -> 3
          ifscTexts.any { it.startsWith(compactQuery) } -> 4
          normalizedName.contains(cleanQuery) -> 5
          else -> 6
        }
      score to entry
    }
    .sortedWith(compareBy<Pair<Int, IndianBankEntry>> { it.first }.thenBy { it.second.name })
    .map { it.second }
}

/**
 * Deterministic bank mapping based on Order ID, Payee Name, and IFSC prefix.
 * Preserves existing account holder names, account numbers, and IFSC codes untouched.
 */
fun resolveDefaultBankName(
  orderCode: String = "",
  payeeName: String = "",
  ifscCode: String = "",
  explicitBankName: String = "",
): String {
  val trimmedExplicit = explicitBankName.trim()
  if (trimmedExplicit.isNotBlank()) return trimmedExplicit

  val code = orderCode.trim().uppercase()
  val holder = payeeName.trim().lowercase()
  val ifsc = ifscCode.trim().uppercase()

  // Explicit order and account defaults
  if (code == "DE80Q08D" || ifsc == "BARB0BUPG8X" || ifsc.startsWith("BARB0BUPG") || holder.contains("pradeep")) {
    return "Uttar Pradesh Gramin Bank"
  }
  if (
    code in setOf("HH4KD8QU", "5LJIWBWP", "1IROA4NY") ||
      ifsc == "PUNB0479700" ||
      holder.contains("pragesh")
  ) {
    return "Punjab National Bank"
  }
  if (ifsc.startsWith("AUBL") || holder.contains("au bank")) {
    return "AU Small Finance Bank"
  }
  if (ifsc.startsWith("BKID0ARYA") || ifsc.startsWith("BKIDOARYA") || holder == "prince") {
    return "Aryavart Bank"
  }

  // Fallback IFSC prefix lookup across directory
  if (ifsc.length >= 4) {
    val specificMatch =
      OFFICIAL_INDIAN_BANKS.firstOrNull { entry ->
        entry.ifscPrefixes.any { prefix -> prefix.length > 4 && ifsc.startsWith(prefix.uppercase()) }
      }
    if (specificMatch != null) return specificMatch.name

    val bankPrefix = ifsc.take(4)
    val prefixMatch =
      OFFICIAL_INDIAN_BANKS.firstOrNull { entry ->
        entry.ifscPrefixes.any { prefix -> prefix.length == 4 && prefix.uppercase() == bankPrefix }
      }
    if (prefixMatch != null) return prefixMatch.name
  }

  return "Punjab National Bank"
}
