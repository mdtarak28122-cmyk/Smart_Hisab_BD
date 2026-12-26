package com.example.core.util

import com.example.data.repository.ProductFormData

data class ReceiptTemplateOption(
    val key: String,
    val bn: String,
    val en: String,
    val badgeBn: String,
    val badgeEn: String
) {
    fun label(isBengali: Boolean): String = if (isBengali) bn else en
    fun badge(isBengali: Boolean): String = if (isBengali) badgeBn else badgeEn
}

data class ServicePresetItem(
    val nameBn: String,
    val nameEn: String,
    val unit: String,
    val defaultPricePaisa: Long,
    val descriptionBn: String
)

object ShopPresetCatalog {

    const val TEMPLATE_MODERN = "MODERN"
    const val TEMPLATE_SERVICE_DETAILED = "SERVICE_DETAILED"
    const val TEMPLATE_COMPACT = "COMPACT"
    const val TEMPLATE_PHARMACY = "PHARMACY"
    const val TEMPLATE_RETAIL = "RETAIL"

    val receiptTemplates = listOf(
        ReceiptTemplateOption(
            TEMPLATE_MODERN,
            "আধুনিক সাধারণ রশিদ",
            "Modern Standard",
            "বিক্রয় রশিদ",
            "SALES RECEIPT"
        ),
        ReceiptTemplateOption(
            TEMPLATE_SERVICE_DETAILED,
            "সেবা ও অনলাইন সার্ভিস (বিস্তারিত)",
            "Service & Online Center",
            "সার্ভিস মেমো / রশিদ",
            "SERVICE RECEIPT"
        ),
        ReceiptTemplateOption(
            TEMPLATE_COMPACT,
            "কম্প্যাক্ট থার্মাল রশিদ",
            "Compact Thermal",
            "ক্যাশ মেমো",
            "CASH MEMO"
        ),
        ReceiptTemplateOption(
            TEMPLATE_PHARMACY,
            "ফার্মেসি / মেডিকেল মেমো",
            "Pharmacy / Medical",
            "ফার্মেসি রশিদ",
            "PHARMACY RECEIPT"
        ),
        ReceiptTemplateOption(
            TEMPLATE_RETAIL,
            "রিটেইল ও পোশাক মেমো",
            "Retail & Apparel",
            "ট্যাক্স / বিক্রয় মেমো",
            "RETAIL INVOICE"
        )
    )

    fun templateForCategory(categoryKey: String): String = when (categoryKey) {
        "COMPUTER_ONLINE", "PHOTOCOPY_PRINTING" -> TEMPLATE_SERVICE_DETAILED
        "PHARMACY" -> TEMPLATE_PHARMACY
        "CLOTHING", "ELECTRONICS", "MOBILE_ELECTRONICS" -> TEMPLATE_RETAIL
        else -> TEMPLATE_MODERN
    }

    fun defaultFooterForCategory(categoryKey: String, isBengali: Boolean): String = when (categoryKey) {
        "COMPUTER_ONLINE", "PHOTOCOPY_PRINTING" ->
            if (isBengali) "সকল অনলাইন ও ডিজিটাল সেবার জন্য ধন্যবাদ! আবার আসবেন।"
            else "Thank you for choosing our digital & online services!"
        "PHARMACY" ->
            if (isBengali) "সুস্থ থাকুন! ওষুধ যাচাই করে নিন।"
            else "Stay healthy! Please verify medicines before leaving."
        else ->
            if (isBengali) "ধন্যবাদ, আবার আসবেন!" else "Thank you, please visit again!"
    }

    fun defaultTermsForCategory(categoryKey: String, isBengali: Boolean): String = when (categoryKey) {
        "COMPUTER_ONLINE", "PHOTOCOPY_PRINTING" ->
            if (isBengali) "১। অনলাইন আবেদনের তথ্য ও কাগজপত্র গ্রাহক নিজে যাচাই করবেন।\n২। সাবমিট করা আবেদনের ফি ফেরতযোগ্য নয়।"
            else "1. Customers must verify submitted online application details.\n2. Submitted application fees are non-refundable."
        "MOBILE_ELECTRONICS", "ELECTRONICS" ->
            if (isBengali) "১। ওয়ারেন্টি দাবির জন্য মূল রশিদ সংরক্ষণ করুন।\n২। ভৌত ক্ষতিগ্রস্ত পণ্য ফেরতযোগ্য নয়।"
            else "1. Keep original receipt for warranty claims.\n2. Physically damaged items are non-returnable."
        "CLOTHING" ->
            if (isBengali) "১। ৭ দিনের মধ্যে অব্যবহৃত ও ট্যাগসহ পণ্য পরিবর্তনযোগ্য।\n২। নগদ টাকা ফেরত দেওয়া হয় না।"
            else "1. Unused items with tags exchangeable within 7 days.\n2. No cash refund."
        "PHARMACY" ->
            if (isBengali) "১। কাটা পাতা বা ফ্রিজে রাখা ওষুধ ফেরতযোগ্য নয়।"
            else "1. Cut strips or refrigerated medicines are non-returnable."
        else ->
            if (isBengali) "১। পণ্য বা সেবা গ্রহণের সময় হিসাব ও রশিদ বুঝে নিন।"
            else "1. Please verify items and amounts upon receiving the receipt."
    }

    fun receiptHeading(templateKey: String, receiptType: String, isBengali: Boolean): String {
        if (receiptType == "PAYMENT") {
            return if (isBengali) "পেমেন্ট ও বাকি আদায় রশিদ" else "PAYMENT RECEIPT"
        }
        val opt = receiptTemplates.firstOrNull { it.key == templateKey } ?: receiptTemplates.first()
        return opt.badge(isBengali)
    }

    /**
     * Starter service catalog tailored for TAREK COMPUTER BD
     * (Computer & Online Service Center, Photocopy & Digital Services).
     */
    val tarekComputerBdServices = listOf(
        ServicePresetItem(
            nameBn = "অনলাইন আবেদন ও চাকরির আবেদন",
            nameEn = "Online & Job Application",
            unit = "SERVICE",
            defaultPricePaisa = 100_00L,
            descriptionBn = "সরকারি/বেসরকারি চাকরির অনলাইন ফরম পূরণ"
        ),
        ServicePresetItem(
            nameBn = "ভর্তি আবেদন ও অন্যান্য অনলাইন আবেদন",
            nameEn = "Admission & Other Online Form",
            unit = "SERVICE",
            defaultPricePaisa = 100_00L,
            descriptionBn = "কলেজ/বিশ্ববিদ্যালয় ভর্তি ও অন্যান্য আবেদন"
        ),
        ServicePresetItem(
            nameBn = "ফটোকপি (সাদা-কালো ও রঙিন)",
            nameEn = "Photocopy (B&W / Color)",
            unit = "PAGE",
            defaultPricePaisa = 5_00L,
            descriptionBn = "সাদা-কালো বা রঙিন ফটোকপি প্রতি পাতা"
        ),
        ServicePresetItem(
            nameBn = "ছবি প্রিন্ট",
            nameEn = "Photo Print",
            unit = "SET",
            defaultPricePaisa = 50_00L,
            descriptionBn = "পাসপোর্ট/স্ট্যাম্প সাইজ ছবি প্রিন্ট"
        ),
        ServicePresetItem(
            nameBn = "স্ক্যান কপি",
            nameEn = "Scan Copy",
            unit = "PAGE",
            defaultPricePaisa = 20_00L,
            descriptionBn = "ডকুমেন্ট স্ক্যান ও PDF/JPG ডেলিভারি"
        ),
        ServicePresetItem(
            nameBn = "প্রিন্ট ও কম্পিউটার কম্পোজ",
            nameEn = "Print & Computer Compose",
            unit = "PAGE",
            defaultPricePaisa = 20_00L,
            descriptionBn = "বাংলা ও ইংরেজি টাইপিং ও প্রিন্ট"
        ),
        ServicePresetItem(
            nameBn = "ডকুমেন্ট তৈরি ও সম্পাদনা",
            nameEn = "Document Creation & Editing",
            unit = "JOB",
            defaultPricePaisa = 50_00L,
            descriptionBn = "CV, আবেদনপত্র, Word/Excel ফরম্যাট ও এডিটিং"
        ),
        ServicePresetItem(
            nameBn = "অন্যান্য অনলাইন ও ডিজিটাল সেবা",
            nameEn = "Other Online & Digital Services",
            unit = "SERVICE",
            defaultPricePaisa = 50_00L,
            descriptionBn = "ইমেইল, NID/জন্মনিবন্ধন সহায়তা ও ডিজিটাল কাজ"
        )
    )

    fun toProductForms(items: List<ServicePresetItem>): List<ProductFormData> {
        return items.mapIndexed { idx, s ->
            ProductFormData(
                name = s.nameBn,
                productCode = "SRV-${(idx + 1).toString().padStart(2, '0')}",
                category = "SERVICE",
                purchasePricePaisa = 0L,
                sellingPricePaisa = s.defaultPricePaisa,
                stockQtyMilli = 0L,
                unit = s.unit,
                minStockAlertMilli = 0L
            )
        }
    }
}
