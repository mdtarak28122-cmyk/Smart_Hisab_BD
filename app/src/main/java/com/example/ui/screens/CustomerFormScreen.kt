package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.core.i18n.Strings
import com.example.core.util.MediaStorageUtil
import com.example.data.local.CustomerEntity
import com.example.data.repository.CustomerFormData
import com.example.data.repository.DuplicateCheckResult
import com.example.ui.components.ImagePickerCard
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerFormScreen(
    strings: Strings,
    existingCustomer: CustomerEntity?,
    onBack: () -> Unit,
    onCheckDuplicates: (mobile: String, nid: String, excludeId: String?, (DuplicateCheckResult) -> Unit) -> Unit,
    onSave: (CustomerFormData, (Result<CustomerEntity>) -> Unit) -> Unit,
    onViewExisting: (CustomerEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)

    var name by rememberSaveable { mutableStateOf(existingCustomer?.name.orEmpty()) }
    var mobile by rememberSaveable { mutableStateOf(existingCustomer?.mobileNumber.orEmpty()) }
    var nid by rememberSaveable { mutableStateOf(existingCustomer?.nidNumber.orEmpty()) }
    var address by rememberSaveable { mutableStateOf(existingCustomer?.address.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existingCustomer?.notes.orEmpty()) }
    var photoPath by rememberSaveable { mutableStateOf(existingCustomer?.photoPath) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var duplicateDialog by remember { mutableStateOf<DuplicateCheckResult?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageUtil.copyImageToInternalStorage(context, uri, "customer")
                    .onSuccess { photoPath = it }
                    .onFailure { errorText = it.localizedMessage }
            }
        }
    }

    fun performSave() {
        val form = CustomerFormData(name, mobile, nid, photoPath, address, notes)
        saving = true
        onSave(form) { res ->
            saving = false
            res.onFailure { errorText = it.localizedMessage }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingCustomer == null) strings.newCustomerTitle else strings.editCustomerTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("customer_form_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                // Important Optional Entry Rule Banner
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.optionalEntryRule,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (existingCustomer != null) {
                    Spacer(Modifier.height(10.dp))
                    StatusPill(
                        text = "${strings.customerIdLabel}: ${existingCustomer.customerCode}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Customer Photo Picker
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ImagePickerCard(
                        label = strings.customerPhoto,
                        imagePath = photoPath,
                        pickLabel = strings.pickImage,
                        removeLabel = strings.removeImage,
                        onPickClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onRemoveClick = { photoPath = null },
                        testTag = "pick_customer_photo",
                        modifier = Modifier.width(180.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text(strings.customerName) },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it; errorText = null },
                    label = { Text(strings.mobileNumber) },
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("customer_mobile_input")
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = nid,
                    onValueChange = { nid = it; errorText = null },
                    label = { Text(strings.nidNumber) },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("customer_nid_input")
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorText = null },
                    label = { Text(strings.address) },
                    leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                    minLines = 2,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("customer_address_input")
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it; errorText = null },
                    label = { Text(strings.additionalNotes) },
                    leadingIcon = { Icon(Icons.Outlined.Notes, contentDescription = null) },
                    minLines = 2,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("customer_notes_input")
                )

                if (errorText != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    enabled = !saving,
                    onClick = {
                        val form = CustomerFormData(name, mobile, nid, photoPath, address, notes)
                        if (!form.hasAnyData()) {
                            errorText = strings.errorAllCustomerEmpty
                            return@Button
                        }
                        if (mobile.isNotBlank() || nid.isNotBlank()) {
                            onCheckDuplicates(mobile, nid, existingCustomer?.id) { dup ->
                                if (dup.hasDuplicate) {
                                    duplicateDialog = dup
                                } else {
                                    performSave()
                                }
                            }
                        } else {
                            performSave()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_customer_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = if (existingCustomer == null) strings.saveCustomerBtn else strings.updateCustomerBtn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    duplicateDialog?.let { dup ->
        val matched = dup.mobileMatch ?: dup.nidMatch
        AlertDialog(
            onDismissRequest = { duplicateDialog = null },
            title = { Text(strings.duplicateWarningTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dup.mobileMatch != null) {
                        Text(
                            text = "${strings.duplicateMobileMsg} (${dup.mobileMatch.customerCode}: ${dup.mobileMatch.name ?: strings.unnamedCustomer})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (dup.nidMatch != null) {
                        Text(
                            text = "${strings.duplicateNidMsg} (${dup.nidMatch.customerCode}: ${dup.nidMatch.name ?: strings.unnamedCustomer})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        duplicateDialog = null
                        performSave()
                    },
                    modifier = Modifier.testTag("duplicate_save_anyway_button")
                ) {
                    Text(strings.saveAnyway)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (matched != null) {
                        OutlinedButton(onClick = {
                            duplicateDialog = null
                            onViewExisting(matched)
                        }) {
                            Text(strings.viewExisting)
                        }
                    }
                    TextButton(onClick = { duplicateDialog = null }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }
}
