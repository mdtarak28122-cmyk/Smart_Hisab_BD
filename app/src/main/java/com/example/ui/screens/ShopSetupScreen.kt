package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.Strings
import com.example.core.i18n.shopCategories
import com.example.core.util.MediaStorageUtil
import com.example.core.util.ShopPresetCatalog
import com.example.data.local.ShopEntity
import com.example.data.repository.ShopFormData
import com.example.ui.components.DrawableArtBanner
import com.example.ui.components.ImagePickerCard
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShopSetupScreen(
    strings: Strings,
    existingShop: ShopEntity?,
    defaultOwnerName: String?,
    isFirstTimeSetup: Boolean,
    onToggleLanguage: () -> Unit,
    onBack: (() -> Unit)?,
    onSave: (ShopFormData, (Result<ShopEntity>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var shopName by rememberSaveable { mutableStateOf(existingShop?.shopName ?: "") }
    var ownerName by rememberSaveable { mutableStateOf(existingShop?.ownerName ?: defaultOwnerName.orEmpty()) }
    var primaryPhone by rememberSaveable { mutableStateOf(existingShop?.primaryPhone ?: "") }
    var altPhone by rememberSaveable { mutableStateOf(existingShop?.altPhone ?: "") }
    var address by rememberSaveable { mutableStateOf(existingShop?.address ?: "") }
    var email by rememberSaveable { mutableStateOf(existingShop?.email ?: "") }
    var category by rememberSaveable { mutableStateOf(existingShop?.category ?: "GROCERY") }
    var customCategoryLabel by rememberSaveable { mutableStateOf(existingShop?.customCategoryLabel ?: "") }
    var receiptTemplate by rememberSaveable {
        mutableStateOf(existingShop?.receiptTemplate ?: ShopPresetCatalog.TEMPLATE_MODERN)
    }
    var termsAndConditions by rememberSaveable {
        mutableStateOf(
            existingShop?.termsAndConditions
                ?: ShopPresetCatalog.defaultTermsForCategory(category, strings.isBengali)
        )
    }
    var footerMessage by rememberSaveable {
        mutableStateOf(
            existingShop?.footerMessage
                ?: if (strings.isBengali) "ধন্যবাদ, আবার আসবেন!" else "Thank you, please visit again!"
        )
    }
    var description by rememberSaveable { mutableStateOf(existingShop?.businessDescription ?: "") }
    val canEditReceiptTemplate = existingShop?.allowCustomReceipt ?: true
    var logoPath by rememberSaveable { mutableStateOf(existingShop?.logoPath) }
    var ownerPhotoPath by rememberSaveable { mutableStateOf(existingShop?.ownerPhotoPath) }
    var signaturePath by rememberSaveable { mutableStateOf(existingShop?.signaturePath) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    var activePickerSlot by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activePickerSlot ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val res = MediaStorageUtil.copyImageToInternalStorage(context, uri, slot)
                res.onSuccess { path ->
                    when (slot) {
                        "logo" -> logoPath = path
                        "owner" -> ownerPhotoPath = path
                        "signature" -> signaturePath = path
                    }
                }.onFailure {
                    errorText = it.localizedMessage
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingShop == null) strings.shopSetupTitle else strings.editShopTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("shop_setup_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (isFirstTimeSetup) {
                        LanguageToggleChip(
                            isBengali = strings.isBengali,
                            onToggle = onToggleLanguage,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                DrawableArtBanner(
                    resId = R.drawable.img_shop_setup_banner,
                    contentDescription = strings.shopSetupTitle,
                    height = 148.dp
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = strings.shopSetupSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (existingShop != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill(
                        text = "${strings.shopIdLabel}: ${existingShop.shopCode}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Media Pickers Row (Logo, Owner Photo, Signature) — Zero-permission Photo Picker
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ImagePickerCard(
                        label = strings.shopLogoLabel,
                        imagePath = logoPath,
                        pickLabel = strings.pickImage,
                        removeLabel = strings.removeImage,
                        onPickClick = {
                            activePickerSlot = "logo"
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemoveClick = { logoPath = null },
                        testTag = "pick_shop_logo",
                        modifier = Modifier.weight(1f)
                    )
                    ImagePickerCard(
                        label = strings.ownerPhotoLabel,
                        imagePath = ownerPhotoPath,
                        pickLabel = strings.pickImage,
                        removeLabel = strings.removeImage,
                        onPickClick = {
                            activePickerSlot = "owner"
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemoveClick = { ownerPhotoPath = null },
                        testTag = "pick_owner_photo",
                        modifier = Modifier.weight(1f)
                    )
                    ImagePickerCard(
                        label = strings.signatureLabel,
                        imagePath = signaturePath,
                        pickLabel = strings.pickImage,
                        removeLabel = strings.removeImage,
                        onPickClick = {
                            activePickerSlot = "signature"
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemoveClick = { signaturePath = null },
                        testTag = "pick_signature_image",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it; errorText = null },
                    label = { Text(strings.shopNameReq) },
                    leadingIcon = { Icon(Icons.Outlined.Store, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("shop_name_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text(strings.ownerName) },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("shop_owner_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = primaryPhone,
                        onValueChange = { primaryPhone = it },
                        label = { Text(strings.primaryPhone) },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).testTag("shop_phone_input")
                    )
                    OutlinedTextField(
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = { Text(strings.altPhone) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).testTag("shop_alt_phone_input")
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.shopAddress) },
                    leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                    shape = MaterialTheme.shapes.small,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("shop_address_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.shopEmail) },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("shop_email_input")
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = strings.shopCategory,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        if (shopName.isBlank()) shopName = "TAREK COMPUTER BD"
                        category = "COMPUTER_ONLINE"
                        customCategoryLabel = if (strings.isBengali) "কম্পিউটার ও অনলাইন সার্ভিস সেন্টার" else "Computer & Online Service Center"
                        if (canEditReceiptTemplate) receiptTemplate = ShopPresetCatalog.TEMPLATE_SERVICE_DETAILED
                        footerMessage = ShopPresetCatalog.defaultFooterForCategory("COMPUTER_ONLINE", strings.isBengali)
                        termsAndConditions = ShopPresetCatalog.defaultTermsForCategory("COMPUTER_ONLINE", strings.isBengali)
                        if (description.isBlank()) {
                            description = if (strings.isBengali) {
                                "অনলাইন আবেদন, চাকরির/ভর্তি আবেদন, ফটোকপি, ছবি প্রিন্ট, স্ক্যান, কম্পোজ ও ডিজিটাল সেবা"
                            } else {
                                "Online applications, job/admission forms, photocopy, photo print, scan, compose & digital services"
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("preset_tarek_computer_button")
                ) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (strings.isBengali) "TAREK COMPUTER BD প্রিসেট প্রয়োগ করুন"
                        else "Apply TAREK COMPUTER BD Preset"
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    shopCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat.key,
                            onClick = {
                                category = cat.key
                                if (canEditReceiptTemplate) {
                                    receiptTemplate = ShopPresetCatalog.templateForCategory(cat.key)
                                }
                                if (termsAndConditions.isBlank() || existingShop == null) {
                                    termsAndConditions = ShopPresetCatalog.defaultTermsForCategory(cat.key, strings.isBengali)
                                }
                                if (footerMessage.isBlank() || existingShop == null) {
                                    footerMessage = ShopPresetCatalog.defaultFooterForCategory(cat.key, strings.isBengali)
                                }
                            },
                            label = { Text(cat.label(strings.isBengali)) },
                            modifier = Modifier.testTag("shop_cat_${cat.key}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = customCategoryLabel,
                    onValueChange = { customCategoryLabel = it },
                    label = {
                        Text(
                            if (strings.isBengali) "কাস্টম ব্যবসার ধরন / সাব-হেডিং (ঐচ্ছিক)"
                            else "Custom Business Type / Subtitle (Optional)"
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shop_custom_category_input")
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (strings.isBengali) "রশিদের ডিজাইন / টেমপ্লেট" else "Receipt Design Template",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!canEditReceiptTemplate) {
                    Text(
                        text = if (strings.isBengali) "Super Admin কর্তৃক রশিদ টেমপ্লেট লক করা আছে।"
                        else "Receipt template locked by Super Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ShopPresetCatalog.receiptTemplates.forEach { tpl ->
                        FilterChip(
                            selected = receiptTemplate == tpl.key,
                            enabled = canEditReceiptTemplate,
                            onClick = { receiptTemplate = tpl.key },
                            label = { Text(tpl.label(strings.isBengali)) },
                            modifier = Modifier.testTag("receipt_tpl_${tpl.key}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = footerMessage,
                    onValueChange = { footerMessage = it },
                    label = { Text(strings.footerMessage) },
                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shop_footer_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = termsAndConditions,
                    onValueChange = { termsAndConditions = it },
                    label = { Text(if (strings.isBengali) "রশিদের শর্তাবলি (Terms & Conditions)" else "Receipt Terms & Conditions") },
                    leadingIcon = { Icon(Icons.Outlined.Gavel, contentDescription = null) },
                    shape = MaterialTheme.shapes.small,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("shop_terms_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.businessDescription) },
                    shape = MaterialTheme.shapes.small,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("shop_description_input")
                )

                if (errorText != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    enabled = !saving,
                    onClick = {
                        if (shopName.trim().isEmpty()) {
                            errorText = strings.errorShopNameRequired
                            return@Button
                        }
                        saving = true
                        onSave(
                            ShopFormData(
                                shopName = shopName,
                                logoPath = logoPath,
                                ownerName = ownerName,
                                primaryPhone = primaryPhone,
                                altPhone = altPhone,
                                address = address,
                                email = email,
                                ownerPhotoPath = ownerPhotoPath,
                                signaturePath = signaturePath,
                                category = category,
                                customCategoryLabel = customCategoryLabel,
                                receiptTemplate = receiptTemplate,
                                termsAndConditions = termsAndConditions,
                                footerMessage = footerMessage,
                                businessDescription = description
                            )
                        ) { res ->
                            saving = false
                            res.onFailure { errorText = it.localizedMessage }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_shop_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = strings.saveShopBtn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
