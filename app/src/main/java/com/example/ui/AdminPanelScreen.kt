package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.WebsiteEntity
import com.example.ui.theme.AnimeBorder
import com.example.ui.theme.AnimeDarkBackground
import com.example.ui.theme.AnimeDarkSurface
import com.example.ui.theme.AnimeDarkSurfaceElevated
import com.example.ui.theme.AnimeDarkSurfaceVariant
import com.example.ui.theme.AnimeError
import com.example.ui.theme.AnimePrimaryViolet
import com.example.ui.theme.AnimeTextPrimary
import com.example.ui.theme.AnimeTextSecondary
import kotlinx.coroutines.launch

@Composable
fun AdminPanelScreen(
    websites: List<WebsiteEntity>,
    onNavigateHome: () -> Unit,
    onAddWebsite: (url: String, name: String?, iconUrl: String?, onResult: (Boolean, String) -> Unit) -> Unit,
    onRemoveWebsite: (id: String, onResult: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var websiteUrl by remember { mutableStateOf("") }
    var websiteName by remember { mutableStateOf("") }
    var websiteIconUrl by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var websiteToRemove by remember { mutableStateOf<WebsiteEntity?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val submitAddWebsite = {
        focusManager.clearFocus()
        val trimmedUrl = websiteUrl.trim()
        val trimmedName = websiteName.trim().ifEmpty { null }
        val trimmedIcon = websiteIconUrl.trim().ifEmpty { null }

        if (trimmedUrl.isEmpty()) {
            urlError = "Website URL is required"
        } else {
            urlError = null
            isSubmitting = true
            onAddWebsite(trimmedUrl, trimmedName, trimmedIcon) { success, message ->
                isSubmitting = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
                if (success) {
                    websiteUrl = ""
                    websiteName = ""
                    websiteIconUrl = ""
                    urlError = null
                } else {
                    urlError = message
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_panel_screen"),
        containerColor = AnimeDarkBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AnimeDarkSurface)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Return to Home button [ ← Home ]
                TextButton(
                    onClick = onNavigateHome,
                    modifier = Modifier.testTag("admin_back_home_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to Home",
                        tint = AnimePrimaryViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "← Home",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AnimePrimaryViolet
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "Administrator Panel",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AnimeTextPrimary,
                    modifier = Modifier.padding(end = 16.dp)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 20.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // SECTION 1: ADD WEBSITE
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AnimeBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "ADD WEBSITE",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = AnimePrimaryViolet
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Website URL input (Required)
                        Text(
                            text = "Website URL *",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = AnimeTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = websiteUrl,
                            onValueChange = {
                                websiteUrl = it
                                if (urlError != null) urlError = null
                            },
                            placeholder = { Text("https://watchanimeworld.one/", color = AnimeTextSecondary) },
                            singleLine = true,
                            isError = urlError != null,
                            supportingText = urlError?.let { { Text(it, color = AnimeError) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_website_url_input"),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AnimePrimaryViolet,
                                unfocusedBorderColor = AnimeBorder,
                                focusedTextColor = AnimeTextPrimary,
                                unfocusedTextColor = AnimeTextPrimary,
                                focusedContainerColor = AnimeDarkSurfaceElevated,
                                unfocusedContainerColor = AnimeDarkSurfaceElevated
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Site Title input (Optional - auto-detected if left empty)
                        Text(
                            text = "Site Title (Optional)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = AnimeTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = websiteName,
                            onValueChange = {
                                websiteName = it
                            },
                            placeholder = { Text("Auto-detects from site title", color = AnimeTextSecondary) },
                            singleLine = true,
                            supportingText = {
                                Text("Default: Auto-detected from site. Enter text to change it.", color = AnimeTextSecondary)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_website_name_input"),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AnimePrimaryViolet,
                                unfocusedBorderColor = AnimeBorder,
                                focusedTextColor = AnimeTextPrimary,
                                unfocusedTextColor = AnimeTextPrimary,
                                focusedContainerColor = AnimeDarkSurfaceElevated,
                                unfocusedContainerColor = AnimeDarkSurfaceElevated
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Custom Icon / Favicon URL (Optional - auto-grabbed if left empty)
                        Text(
                            text = "Icon / Favicon URL (Optional)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = AnimeTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = websiteIconUrl,
                            onValueChange = {
                                websiteIconUrl = it
                            },
                            placeholder = { Text("Auto-grabs site favicon", color = AnimeTextSecondary) },
                            singleLine = true,
                            supportingText = {
                                Text("Default: Auto-grabs site favicon. Enter custom URL to change it.", color = AnimeTextSecondary)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_website_icon_input"),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (!isSubmitting) submitAddWebsite() }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AnimePrimaryViolet,
                                unfocusedBorderColor = AnimeBorder,
                                focusedTextColor = AnimeTextPrimary,
                                unfocusedTextColor = AnimeTextPrimary,
                                focusedContainerColor = AnimeDarkSurfaceElevated,
                                unfocusedContainerColor = AnimeDarkSurfaceElevated
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Add Website Button
                        Button(
                            onClick = { submitAddWebsite() },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_website_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AnimePrimaryViolet
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSubmitting) "Detecting & Adding..." else "+ Add Website",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // SECTION 2: REMOVE WEBSITE
            item {
                Text(
                    text = "REMOVE WEBSITE",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = AnimePrimaryViolet,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (websites.isEmpty()) {
                item {
                    Text(
                        text = "No websites to remove.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AnimeTextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            } else {
                items(websites, key = { it.id }) { website ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_website_item_${website.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AnimeBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Favicon preview
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AnimeDarkSurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = website.getEffectiveIconUrl(),
                                    contentDescription = "Website Favicon",
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = website.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = AnimeTextPrimary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = website.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnimeTextSecondary,
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Strictly [ Remove ] button. NO Edit button!
                            Button(
                                onClick = { websiteToRemove = website },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AnimeError.copy(alpha = 0.15f),
                                    contentColor = AnimeError
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("remove_website_button_${website.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialog
    websiteToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { websiteToRemove = null },
            modifier = Modifier.testTag("confirm_remove_dialog"),
            title = {
                Text(
                    text = "Remove this website?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = AnimeTextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Are you sure you want to remove '${target.name}'?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AnimeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = target.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = AnimePrimaryViolet
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        websiteToRemove = null
                        onRemoveWebsite(id) { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnimeError),
                    modifier = Modifier.testTag("confirm_remove_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { websiteToRemove = null },
                    modifier = Modifier.testTag("cancel_remove_button")
                ) {
                    Text("Cancel", color = AnimeTextPrimary)
                }
            },
            containerColor = AnimeDarkSurface,
            shape = RoundedCornerShape(18.dp)
        )
    }
}
