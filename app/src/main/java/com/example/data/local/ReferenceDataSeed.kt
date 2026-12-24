package com.example.data.local

import android.content.Context
import com.example.util.TextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

object ReferenceDataSeed {

    val defaultUnits: List<MeasurementUnitEntity> = listOf(
        // Top most-used ordered exactly as specified
        MeasurementUnitEntity(symbol = "mg", nameAr = "ملغ", nameEn = "milligram", sortOrder = 1, isCompound = false),
        MeasurementUnitEntity(symbol = "g", nameAr = "غرام", nameEn = "gram", sortOrder = 2, isCompound = false),
        MeasurementUnitEntity(symbol = "mcg", nameAr = "ميكروغرام", nameEn = "microgram", sortOrder = 3, isCompound = false),
        MeasurementUnitEntity(symbol = "μg", nameAr = "ميكروغرام", nameEn = "microgram (mu)", sortOrder = 4, isCompound = false),
        MeasurementUnitEntity(symbol = "mg/ml", nameAr = "ملغ لكل مل", nameEn = "milligram per ml", sortOrder = 5, isCompound = true),
        MeasurementUnitEntity(symbol = "mg/5ml", nameAr = "ملغ لكل 5 مل", nameEn = "milligram per 5 ml", sortOrder = 6, isCompound = true),
        MeasurementUnitEntity(symbol = "g/ml", nameAr = "غرام لكل مل", nameEn = "gram per ml", sortOrder = 7, isCompound = true),
        MeasurementUnitEntity(symbol = "IU", nameAr = "وحدة دولية", nameEn = "international unit", sortOrder = 8, isCompound = false),
        MeasurementUnitEntity(symbol = "mIU", nameAr = "ملي وحدة دولية", nameEn = "milli-international unit", sortOrder = 9, isCompound = false),
        MeasurementUnitEntity(symbol = "ml", nameAr = "ملليلتر", nameEn = "milliliter", sortOrder = 10, isCompound = false),
        MeasurementUnitEntity(symbol = "%", nameAr = "نسبة مئوية", nameEn = "percent", sortOrder = 11, isCompound = false),
        // Additional pharmaceutical units
        MeasurementUnitEntity(symbol = "ng", nameAr = "نانوغرام", nameEn = "nanogram", sortOrder = 12, isCompound = false),
        MeasurementUnitEntity(symbol = "pg", nameAr = "بيكوغرام", nameEn = "picogram", sortOrder = 13, isCompound = false),
        MeasurementUnitEntity(symbol = "kg", nameAr = "كيلوغرام", nameEn = "kilogram", sortOrder = 14, isCompound = false),
        MeasurementUnitEntity(symbol = "L", nameAr = "لتر", nameEn = "liter", sortOrder = 15, isCompound = false),
        MeasurementUnitEntity(symbol = "mmol", nameAr = "مليمول", nameEn = "millimole", sortOrder = 16, isCompound = false),
        MeasurementUnitEntity(symbol = "mol", nameAr = "مول", nameEn = "mole", sortOrder = 17, isCompound = false),
        MeasurementUnitEntity(symbol = "mEq", nameAr = "ملي مكافئ", nameEn = "milliequivalent", sortOrder = 18, isCompound = false),
        MeasurementUnitEntity(symbol = "IU/ml", nameAr = "وحدة دولية لكل مل", nameEn = "IU per ml", sortOrder = 19, isCompound = true),
        MeasurementUnitEntity(symbol = "mg/g", nameAr = "ملغ لكل غرام", nameEn = "milligram per gram", sortOrder = 20, isCompound = true),
        MeasurementUnitEntity(symbol = "mcg/ml", nameAr = "ميكروغرام لكل مل", nameEn = "microgram per ml", sortOrder = 21, isCompound = true),
        MeasurementUnitEntity(symbol = "mcg/dose", nameAr = "ميكروغرام لكل جرعة", nameEn = "microgram per dose", sortOrder = 22, isCompound = true),
        MeasurementUnitEntity(symbol = "mg/dose", nameAr = "ملغ لكل جرعة", nameEn = "milligram per dose", sortOrder = 23, isCompound = true),
        MeasurementUnitEntity(symbol = "U", nameAr = "وحدة", nameEn = "unit", sortOrder = 24, isCompound = false),
        MeasurementUnitEntity(symbol = "U/ml", nameAr = "وحدة لكل مل", nameEn = "unit per ml", sortOrder = 25, isCompound = true),
        MeasurementUnitEntity(symbol = "CFU", nameAr = "وحدة مكونة للمستعمرات", nameEn = "colony forming unit", sortOrder = 26, isCompound = false)
    )

    val defaultDosageForms: List<DosageFormEntity> = listOf(
        DosageFormEntity(nameEn = "Tablets", nameAr = "أقراص", sortOrder = 1),
        DosageFormEntity(nameEn = "Capsules", nameAr = "كبسولات", sortOrder = 2),
        DosageFormEntity(nameEn = "Syrup", nameAr = "شراب", sortOrder = 3),
        DosageFormEntity(nameEn = "Suspension", nameAr = "معلق", sortOrder = 4),
        DosageFormEntity(nameEn = "Solution", nameAr = "محلول", sortOrder = 5),
        DosageFormEntity(nameEn = "Injection", nameAr = "حقن", sortOrder = 6),
        DosageFormEntity(nameEn = "Ampoules", nameAr = "أمبولات", sortOrder = 7),
        DosageFormEntity(nameEn = "Vials", nameAr = "قوارير", sortOrder = 8),
        DosageFormEntity(nameEn = "Drops", nameAr = "قطرات", sortOrder = 9),
        DosageFormEntity(nameEn = "Eye Drops", nameAr = "قطرات عيون", sortOrder = 10),
        DosageFormEntity(nameEn = "Ear Drops", nameAr = "قطرات أذن", sortOrder = 11),
        DosageFormEntity(nameEn = "Cream", nameAr = "كريم", sortOrder = 12),
        DosageFormEntity(nameEn = "Ointment", nameAr = "مرهم", sortOrder = 13),
        DosageFormEntity(nameEn = "Gel", nameAr = "جل", sortOrder = 14),
        DosageFormEntity(nameEn = "Spray", nameAr = "بخاخ", sortOrder = 15),
        DosageFormEntity(nameEn = "Nasal Spray", nameAr = "بخاخ أنفي", sortOrder = 16),
        DosageFormEntity(nameEn = "Suppositories", nameAr = "تحاميل", sortOrder = 17),
        DosageFormEntity(nameEn = "Sachets", nameAr = "أكياس", sortOrder = 18),
        DosageFormEntity(nameEn = "Powder", nameAr = "مسحوق", sortOrder = 19),
        DosageFormEntity(nameEn = "Effervescent Tablets", nameAr = "أقراص فوارة", sortOrder = 20),
        DosageFormEntity(nameEn = "Infusion", nameAr = "محلول للتسريب", sortOrder = 21),
        DosageFormEntity(nameEn = "Oral Solution", nameAr = "محلول فموي", sortOrder = 22),
        DosageFormEntity(nameEn = "Inhaler", nameAr = "بخاخ استنشاق", sortOrder = 23),
        DosageFormEntity(nameEn = "Patch", nameAr = "لصقات دوائية", sortOrder = 24),
        DosageFormEntity(nameEn = "Granules", nameAr = "حبيبات", sortOrder = 25),
        DosageFormEntity(nameEn = "Lozenges", nameAr = "أقراص استحلاب", sortOrder = 26)
    )

    val defaultCurrencies: List<CurrencyEntity> = listOf(
        // Top 3 required priority order
        CurrencyEntity("YER", "الريال اليمني", "Yemeni Rial", "🇾🇪", "ر.ي", 1),
        CurrencyEntity("SAR", "الريال السعودي", "Saudi Riyal", "🇸🇦", "ر.س", 2),
        CurrencyEntity("USD", "الدولار الأمريكي", "US Dollar", "🇺🇸", "$", 3),
        // Priority regional & global currencies
        CurrencyEntity("AED", "الدرهم الإماراتي", "UAE Dirham", "🇦🇪", "د.إ", 4),
        CurrencyEntity("EGP", "الجنيه المصري", "Egyptian Pound", "🇪🇬", "ج.م", 5),
        CurrencyEntity("KWD", "الدينار الكويتي", "Kuwaiti Dinar", "🇰🇼", "د.ك", 6),
        CurrencyEntity("BHD", "الدينار البحريني", "Bahraini Dinar", "🇧🇭", "د.ب", 7),
        CurrencyEntity("QAR", "الريال القطري", "Qatari Rial", "🇶🇦", "ر.ق", 8),
        CurrencyEntity("OMR", "الريال العماني", "Omani Rial", "🇴🇲", "ر.ع", 9),
        CurrencyEntity("JOD", "الدينار الأردني", "Jordanian Dinar", "🇯🇴", "د.أ", 10),
        CurrencyEntity("IQD", "الدينار العراقي", "Iraqi Dinar", "🇮🇶", "ع.د", 11),
        CurrencyEntity("LBP", "الليرة اللبنانية", "Lebanese Pound", "🇱🇧", "ل.ل", 12),
        CurrencyEntity("TRY", "الليرة التركية", "Turkish Lira", "🇹🇷", "₺", 13),
        CurrencyEntity("EUR", "اليورو", "Euro", "🇪🇺", "€", 14),
        CurrencyEntity("GBP", "الجنيه الإسترليني", "British Pound", "🇬🇧", "£", 15),
        CurrencyEntity("CHF", "الفرنك السويسري", "Swiss Franc", "🇨🇭", "CHF", 16),
        CurrencyEntity("CAD", "الدولار الكندي", "Canadian Dollar", "🇨🇦", "C$", 17),
        CurrencyEntity("AUD", "الدولار الأسترالي", "Australian Dollar", "🇦🇺", "A$", 18),
        CurrencyEntity("JPY", "الين الياباني", "Japanese Yen", "🇯🇵", "¥", 19),
        CurrencyEntity("CNY", "اليوان الصيني", "Chinese Yuan", "🇨🇳", "¥", 20),
        CurrencyEntity("INR", "الروبية الهندية", "Indian Rupee", "🇮🇳", "₹", 21),
        CurrencyEntity("PKR", "الروبية الباكستانية", "Pakistani Rupee", "🇵🇰", "Rs", 22),
        CurrencyEntity("IDR", "الروبية الإندونيسية", "Indonesian Rupiah", "🇮🇩", "Rp", 23),
        CurrencyEntity("MYR", "الرينغيت الماليزي", "Malaysian Ringgit", "🇲🇾", "RM", 24),
        CurrencyEntity("ZAR", "الراند الجنوب أفريقي", "South African Rand", "🇿🇦", "R", 25),
        // Remaining recognized ISO-4217 world currencies
        CurrencyEntity("AFN", "الأفغاني الأفغاني", "Afghan Afghani", "🇦🇫", "؋", 30),
        CurrencyEntity("ALL", "الليك الألباني", "Albanian Lek", "🇦🇱", "L", 31),
        CurrencyEntity("AMD", "الدرام الأرميني", "Armenian Dram", "🇦🇲", "֏", 32),
        CurrencyEntity("ANG", "جلدر الأنتيل الهولندية", "Netherlands Antillean Guilder", "🇨🇼", "ƒ", 33),
        CurrencyEntity("AOA", "الكوانزا الأنغولية", "Angolan Kwanza", "🇦🇴", "Kz", 34),
        CurrencyEntity("ARS", "البيزو الأرجنتيني", "Argentine Peso", "🇦🇷", "$", 35),
        CurrencyEntity("AWG", "فلورين أروبا", "Aruban Florin", "🇦🇼", "ƒ", 36),
        CurrencyEntity("AZN", "المانات الأذربيجاني", "Azerbaijani Manat", "🇦🇿", "₼", 37),
        CurrencyEntity("BAM", "مارك البوسنة والهرسك", "Bosnia-Herzegovina Mark", "🇧🇦", "KM", 38),
        CurrencyEntity("BBD", "دولار بربادوس", "Barbadian Dollar", "🇧🇧", "$", 39),
        CurrencyEntity("BDT", "التاكا البنغلاديشي", "Bangladeshi Taka", "🇧🇩", "৳", 40),
        CurrencyEntity("BGN", "الليف البلغاري", "Bulgarian Lev", "🇧🇬", "лв", 41),
        CurrencyEntity("BIF", "الفرنك البوروندي", "Burundian Franc", "🇧🇮", "Fr", 42),
        CurrencyEntity("BMD", "دولار برمودا", "Bermudan Dollar", "🇧🇲", "$", 43),
        CurrencyEntity("BND", "دولار بروناي", "Brunei Dollar", "🇧🇳", "$", 44),
        CurrencyEntity("BOB", "البوليفيانو البوليفي", "Bolivian Boliviano", "🇧🇴", "Bs", 45),
        CurrencyEntity("BRL", "الريال البرازيلي", "Brazilian Real", "🇧🇷", "R$", 46),
        CurrencyEntity("BSD", "دولار البهاما", "Bahamian Dollar", "🇧🇸", "$", 47),
        CurrencyEntity("BTN", "النغولتروم البوتاني", "Bhutanese Ngultrum", "🇧🇹", "Nu", 48),
        CurrencyEntity("BWP", "البولا البوتسواني", "Botswanan Pula", "🇧🇼", "P", 49),
        CurrencyEntity("BYN", "الروبل البيلاروسي", "Belarusian Ruble", "🇧🇾", "Br", 50),
        CurrencyEntity("BZD", "دولار بليز", "Belize Dollar", "🇧🇿", "$", 51),
        CurrencyEntity("CDF", "الفرنك الكونغولي", "Congolese Franc", "🇨🇩", "FC", 52),
        CurrencyEntity("CLP", "البيزو التشيلي", "Chilean Peso", "🇨🇱", "$", 53),
        CurrencyEntity("COP", "البيزو الكولومبي", "Colombian Peso", "🇨🇴", "$", 54),
        CurrencyEntity("CRC", "الكولون الكوستاريكي", "Costa Rican Colon", "🇨🇷", "₡", 55),
        CurrencyEntity("CUP", "البيزو الكوبي", "Cuban Peso", "🇨🇺", "$", 56),
        CurrencyEntity("CVE", "إسكودو الرأس الأخضر", "Cape Verdean Escudo", "🇨🇻", "$", 57),
        CurrencyEntity("CZK", "الكرونة التشيكية", "Czech Koruna", "🇨🇿", "Kč", 58),
        CurrencyEntity("DJF", "الفرنك الجيبوتي", "Djiboutian Franc", "🇩🇯", "Fdj", 59),
        CurrencyEntity("DKK", "الكرونة الدنماركية", "Danish Krone", "🇩🇰", "kr", 60),
        CurrencyEntity("DOP", "البيزو الدومينيكاني", "Dominican Peso", "🇩🇴", "$", 61),
        CurrencyEntity("DZD", "الدينار الجزائري", "Algerian Dinar", "🇩🇿", "د.ج", 62),
        CurrencyEntity("ERN", "الناكفا الإريترية", "Eritrean Nakfa", "🇪🇷", "Nfk", 63),
        CurrencyEntity("ETB", "البير الإثيوبي", "Ethiopian Birr", "🇪🇹", "Br", 64),
        CurrencyEntity("FJD", "دولار فيجي", "Fijian Dollar", "🇫🇯", "$", 65),
        CurrencyEntity("FKP", "جنيه جزر فوكلاند", "Falkland Islands Pound", "🇫🇰", "£", 66),
        CurrencyEntity("GEL", "اللاري الجورجي", "Georgian Lari", "🇬🇪", "₾", 67),
        CurrencyEntity("GHS", "السيدي الغاني", "Ghanaian Cedi", "🇬🇭", "₵", 68),
        CurrencyEntity("GIP", "جنيه جبل طارق", "Gibraltar Pound", "🇬🇮", "£", 69),
        CurrencyEntity("GMD", "الدالاسي الغامبي", "Gambian Dalasi", "🇬🇲", "D", 70),
        CurrencyEntity("GNF", "الفرنك الغيني", "Guinean Franc", "🇬🇳", "FG", 71),
        CurrencyEntity("GTQ", "الكيتزال الغواتيمالي", "Guatemalan Quetzal", "🇬🇹", "Q", 72),
        CurrencyEntity("GYD", "دولار غيانا", "Guyanaese Dollar", "🇬🇾", "$", 73),
        CurrencyEntity("HKD", "دولار هونغ كونغ", "Hong Kong Dollar", "🇭🇰", "HK$", 74),
        CurrencyEntity("HNL", "الليمبيرا الهندوراسية", "Honduran Lempira", "🇭🇳", "L", 75),
        CurrencyEntity("HTG", "الجورد الهايتي", "Haitian Gourde", "🇭🇹", "G", 76),
        CurrencyEntity("HUF", "الفورنت المجري", "Hungarian Forint", "🇭🇺", "Ft", 77),
        CurrencyEntity("ILS", "الشيكل", "New Shekel", "🇮🇱", "₪", 78),
        CurrencyEntity("IRR", "الريال الإيراني", "Iranian Rial", "🇮🇷", "﷼", 79),
        CurrencyEntity("ISK", "الكرونة الآيسلندية", "Icelandic Krona", "🇮🇸", "kr", 80),
        CurrencyEntity("JMD", "الدولار الجامايكي", "Jamaican Dollar", "🇯🇲", "$", 81),
        CurrencyEntity("KES", "الشلن الكيني", "Kenyan Shilling", "🇰🇪", "KSh", 82),
        CurrencyEntity("KGS", "السوم القيرغيزي", "Kyrgystani Som", "🇰🇬", "сом", 83),
        CurrencyEntity("KHR", "الريال الكمبودي", "Cambodian Riel", "🇰🇭", "៛", 84),
        CurrencyEntity("KMF", "فرنك جزر القمر", "Comorian Franc", "🇰🇲", "CF", 85),
        CurrencyEntity("KRW", "الوون الكوري الجنوبي", "South Korean Won", "🇰🇷", "₩", 86),
        CurrencyEntity("KYD", "دولار جزر كايمان", "Cayman Islands Dollar", "🇰🇾", "$", 87),
        CurrencyEntity("KZT", "التنغ الكازاخستاني", "Kazakhstani Tenge", "🇰🇿", "₸", 88),
        CurrencyEntity("LAK", "الكيب اللاوسي", "Laotian Kip", "🇱🇦", "₭", 89),
        CurrencyEntity("LKR", "الروبية السريلانكية", "Sri Lankan Rupee", "🇱🇰", "Rs", 90),
        CurrencyEntity("LRD", "الدولار الليبيري", "Liberian Dollar", "🇱🇷", "$", 91),
        CurrencyEntity("LSL", "اللوتي الليسوتو", "Lesotho Loti", "🇱🇸", "L", 92),
        CurrencyEntity("LYD", "الدينار الليبي", "Libyan Dinar", "🇱🇾", "د.ل", 93),
        CurrencyEntity("MAD", "الدرهم المغربي", "Moroccan Dirham", "🇲🇦", "د.م", 94),
        CurrencyEntity("MDL", "الليو المولدوفي", "Moldovan Leu", "🇲🇩", "L", 95),
        CurrencyEntity("MGA", "الأرياري الملغاشي", "Malagasy Ariary", "🇲🇬", "Ar", 96),
        CurrencyEntity("MKD", "الدينار المقدوني", "Macedonian Denar", "🇲🇰", "ден", 97),
        CurrencyEntity("MMK", "الكيات الميانماري", "Myanmar Kyat", "🇲🇲", "K", 98),
        CurrencyEntity("MNT", "التوغريك المنغولي", "Mongolian Tugrik", "🇲🇳", "₮", 99),
        CurrencyEntity("MOP", "الباتاكا الماكاوية", "Macanese Pataca", "🇲🇴", "P", 100),
        CurrencyEntity("MRU", "الأوقية الموريتانية", "Mauritanian Ouguiya", "🇲🇷", "UM", 101),
        CurrencyEntity("MUR", "الروبية الموريشيوسية", "Mauritian Rupee", "🇲🇺", "Rs", 102),
        CurrencyEntity("MVR", "الروفيا المالديفية", "Maldivian Rufiyaa", "🇲🇻", "Rf", 103),
        CurrencyEntity("MWK", "الكواشا الملاوية", "Malawian Kwacha", "🇲🇼", "MK", 104),
        CurrencyEntity("MXN", "البيزو المكسيكي", "Mexican Peso", "🇲🇽", "$", 105),
        CurrencyEntity("MZN", "الميتيكال الموزمبيقي", "Mozambican Metical", "🇲🇿", "MT", 106),
        CurrencyEntity("NAD", "الدولار الناميبي", "Namibian Dollar", "🇳🇦", "$", 107),
        CurrencyEntity("NGN", "النايرا النيجيرية", "Nigerian Naira", "🇳🇬", "₦", 108),
        CurrencyEntity("NIO", "الكوردوبا النيكاراغوية", "Nicaraguan Cordoba", "🇳🇮", "C$", 109),
        CurrencyEntity("NOK", "الكرونة النرويجية", "Norwegian Krone", "🇳🇴", "kr", 110),
        CurrencyEntity("NPR", "الروبية النيبالية", "Nepalese Rupee", "🇳🇵", "Rs", 111),
        CurrencyEntity("NZD", "الدولار النيوزيلندي", "New Zealand Dollar", "🇳🇿", "NZ$", 112),
        CurrencyEntity("PAB", "البالبوا البنمي", "Panamanian Balboa", "🇵🇦", "B/", 113),
        CurrencyEntity("PEN", "السول البيروفي", "Peruvian Sol", "🇵🇪", "S/", 114),
        CurrencyEntity("PGK", "الكينا البابوية", "Papua New Guinean Kina", "🇵🇬", "K", 115),
        CurrencyEntity("PHP", "البيزو الفلبيني", "Philippine Peso", "🇵🇭", "₱", 116),
        CurrencyEntity("PLN", "الزلوتي البولندي", "Polish Zloty", "🇵🇱", "zł", 117),
        CurrencyEntity("PYG", "الغواراني الباراغوياني", "Paraguayan Guarani", "🇵🇾", "₲", 118),
        CurrencyEntity("RON", "الليو الروماني", "Romanian Leu", "🇷🇴", "lei", 119),
        CurrencyEntity("RSD", "الدينار الصربي", "Serbian Dinar", "🇷🇸", "din", 120),
        CurrencyEntity("RUB", "الروبل الروسي", "Russian Ruble", "🇷🇺", "₽", 121),
        CurrencyEntity("RWF", "الفرنك الرواندي", "Rwandan Franc", "🇷🇼", "FRw", 122),
        CurrencyEntity("SBD", "دولار جزر سليمان", "Solomon Islands Dollar", "🇸🇧", "$", 123),
        CurrencyEntity("SCR", "الروبية السيشيلية", "Seychellois Rupee", "🇸🇨", "Rs", 124),
        CurrencyEntity("SDG", "الجنيه السوداني", "Sudanese Pound", "🇸🇩", "ج.س", 125),
        CurrencyEntity("SEK", "الكرونة السويدية", "Swedish Krona", "🇸🇪", "kr", 126),
        CurrencyEntity("SGD", "الدولار السنغافوري", "Singapore Dollar", "🇸🇬", "S$", 127),
        CurrencyEntity("SLL", "الليون السيراليوني", "Sierra Leonean Leone", "🇸🇱", "Le", 128),
        CurrencyEntity("SOS", "الشلن الصومالي", "Somali Shilling", "🇸🇴", "Sh", 129),
        CurrencyEntity("SRD", "الدولار السورينامي", "Surinamese Dollar", "🇸🇷", "$", 130),
        CurrencyEntity("SSP", "جنيه جنوب السودان", "South Sudanese Pound", "🇸🇸", "£", 131),
        CurrencyEntity("STN", "دوبرا ساو تومي", "Sao Tome Dobra", "🇸🇹", "Db", 132),
        CurrencyEntity("SYP", "الليرة السورية", "Syrian Pound", "🇸🇾", "ل.س", 133),
        CurrencyEntity("SZL", "الليلانغيني السوازيلاندي", "Swazi Lilangeni", "🇸🇿", "L", 134),
        CurrencyEntity("THB", "البات التايلاندي", "Thai Baht", "🇹🇭", "฿", 135),
        CurrencyEntity("TJS", "السوموني الطاجيكي", "Tajikistani Somoni", "🇹🇯", "SM", 136),
        CurrencyEntity("TMT", "المانات التركمانستاني", "Turkmenistani Manat", "🇹🇲", "T", 137),
        CurrencyEntity("TND", "الدينار التونسي", "Tunisian Dinar", "🇹🇳", "د.ت", 138),
        CurrencyEntity("TOP", "البانغا التونغي", "Tongan Pa'anga", "🇹🇴", "T$", 139),
        CurrencyEntity("TTD", "دولار ترينيداد وتوباغو", "Trinidad & Tobago Dollar", "🇹🇹", "$", 140),
        CurrencyEntity("TWD", "الدولار التايواني الجديد", "New Taiwan Dollar", "🇹🇼", "NT$", 141),
        CurrencyEntity("TZS", "الشلن التنزاني", "Tanzanian Shilling", "🇹🇿", "TSh", 142),
        CurrencyEntity("UAH", "الهريفنيا الأوكرانية", "Ukrainian Hryvnia", "🇺🇦", "₴", 143),
        CurrencyEntity("UGX", "الشلن الأوغندي", "Ugandan Shilling", "🇺🇬", "USh", 144),
        CurrencyEntity("UYU", "البيزو الأوروغوياني", "Uruguayan Peso", "🇺🇾", "$", 145),
        CurrencyEntity("UZS", "السوم الأوزبكي", "Uzbekistani Som", "🇺🇿", "so'm", 146),
        CurrencyEntity("VES", "البوليفار الفنزويلي", "Venezuelan Bolivar", "🇻🇪", "Bs.S", 147),
        CurrencyEntity("VND", "الدونغ الفيتنامي", "Vietnamese Dong", "🇻🇳", "₫", 148),
        CurrencyEntity("VUV", "الفاتو الفانواتي", "Vanuatu Vatu", "🇻🇺", "VT", 149),
        CurrencyEntity("WST", "التالا الساموي", "Samoan Tala", "🇼🇸", "T", 150),
        CurrencyEntity("XAF", "فرنك وسط أفريقيا", "Central African CFA Franc", "🇨🇲", "FCFA", 151),
        CurrencyEntity("XCD", "دولار شرق الكاريبي", "East Caribbean Dollar", "🇦🇬", "$", 152),
        CurrencyEntity("XOF", "فرنك غرب أفريقيا", "West African CFA Franc", "🇸🇳", "CFA", 153),
        CurrencyEntity("XPF", "فرنك CFP", "CFP Franc", "🇵🇫", "Fr", 154),
        CurrencyEntity("ZMW", "الكواشا الزامبية", "Zambian Kwacha", "🇿🇲", "ZK", 155),
        CurrencyEntity("ZWL", "الدولار الزيمبابوي", "Zimbabwean Dollar", "🇿🇼", "$", 156)
    )

    suspend fun ensureSeeded(context: Context, db: NahbalDatabase) = withContext(Dispatchers.IO) {
        val refDao = db.referenceDao()
        if (refDao.countUnits() == 0) {
            refDao.insertUnits(defaultUnits)
        }
        if (refDao.countDosageForms() == 0) {
            refDao.insertDosageForms(defaultDosageForms)
        }
        if (refDao.countCurrencies() == 0) {
            refDao.insertCurrencies(defaultCurrencies)
        }
        val alertDao = db.alertDao()
        if (alertDao.getSettings() == null) {
            alertDao.upsertSettings(ExpiryAlertSettingsEntity())
        }
        val ingDao = db.activeIngredientDao()
        if (ingDao.countAll() < 1000) {
            seedIngredientsFromAsset(context, ingDao)
        }
    }

    private suspend fun seedIngredientsFromAsset(context: Context, ingDao: ActiveIngredientDao) {
        val ingredients = mutableListOf<ActiveIngredientEntity>()
        val rawAliasesByNameEn = mutableMapOf<String, List<String>>()

        context.assets.open("active_ingredients.tsv").use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                lines.drop(1).forEach { line ->
                    if (line.isBlank()) return@forEach
                    val cols = line.split('\t')
                    if (cols.size < 2) return@forEach
                    val nameEn = cols[0].trim()
                    val nameAr = cols[1].trim()
                    val isCompound = cols.getOrNull(2)?.trim() == "1"
                    val components = cols.getOrNull(3)?.trim().orEmpty()
                    val aliasList = cols.getOrNull(4)?.trim()
                        ?.split(',')
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        ?: emptyList()

                    if (nameEn.isNotEmpty() && nameAr.isNotEmpty()) {
                        ingredients += ActiveIngredientEntity(
                            nameEn = nameEn,
                            nameAr = nameAr,
                            normalizedEn = TextNormalizer.normalize(nameEn),
                            normalizedAr = TextNormalizer.normalize(nameAr),
                            isCompound = isCompound,
                            componentsText = components,
                            isCustom = false
                        )
                        if (aliasList.isNotEmpty()) {
                            rawAliasesByNameEn[nameEn] = aliasList
                        }
                    }
                }
            }
        }

        // Batch insert in chunks to keep memory & transaction times light on mid-range phones
        ingredients.chunked(300).forEach { chunk ->
            ingDao.insertAll(chunk)
        }

        // Fetch mapped IDs and insert normalized aliases linked to exact ingredient IDs
        val idByName = ingDao.getAllIdAndNameEn().associate { it.name_en to it.id }
        val aliasEntities = mutableListOf<IngredientAliasEntity>()
        rawAliasesByNameEn.forEach { (nameEn, aliases) ->
            val ingId = idByName[nameEn] ?: return@forEach
            aliases.forEach { alias ->
                val isArabic = alias.any { it in '\u0600'..'\u06FF' }
                aliasEntities += IngredientAliasEntity(
                    ingredientId = ingId,
                    aliasText = alias,
                    normalizedAlias = TextNormalizer.normalize(alias),
                    language = if (isArabic) "ar" else "en"
                )
            }
        }
        aliasEntities.chunked(400).forEach { chunk ->
            ingDao.insertAliases(chunk)
        }
    }
}
