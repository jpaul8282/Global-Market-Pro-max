package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CleanBorder
import com.example.ui.theme.CleanBorderSubtle
import com.example.ui.theme.CleanDanger
import com.example.ui.theme.CleanDangerContainer
import com.example.ui.theme.CleanOnPrimary
import com.example.ui.theme.CleanPrimary
import com.example.ui.theme.CleanPrimaryContainer
import com.example.ui.theme.CleanSecondary
import com.example.ui.theme.CleanSecondaryContainer
import com.example.ui.theme.CleanSuccess
import com.example.ui.theme.CleanSurface
import com.example.ui.theme.CleanSurfaceSecondary
import com.example.ui.theme.CleanSurfaceVariant
import com.example.ui.theme.CleanTextMuted
import com.example.ui.theme.CleanTextPrimary
import com.example.ui.theme.CleanTextSecondary
import com.example.util.IbanBicValidator

@Composable
fun AddPayoutDestinationDialog(
    viewModel: GlobalMarketViewModel,
    onDismiss: () -> Unit,
    initialMethod: PayoutMethodType = PayoutMethodType.BANK_WIRE,
    onDestinationAdded: (SavedPayoutDestination) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedMethod by remember(initialMethod) { mutableStateOf(initialMethod) }
    var nickname by remember { mutableStateOf("") }
    var selectedCurrencyCode by remember {
        mutableStateOf(
            when (initialMethod) {
                PayoutMethodType.BANK_WIRE -> "EUR"
                PayoutMethodType.PAYPAL -> "USD"
                PayoutMethodType.STRIPE_PAYOUT -> "USD"
            }
        )
    }
    var setAsActive by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Bank Wire fields
    var bankName by remember { mutableStateOf("") }
    var accountHolder by remember { mutableStateOf("") }
    var ibanOrAccount by remember { mutableStateOf("") }
    var swiftBic by remember { mutableStateOf("") }
    var routingNumber by remember { mutableStateOf("") }
    var bankCountry by remember { mutableStateOf("Netherlands") }

    // PayPal fields
    var paypalEmail by remember { mutableStateOf("") }
    var paypalRecipient by remember { mutableStateOf("") }
    var paypalMeHandle by remember { mutableStateOf("") }

    // Stripe External Account fields
    var stripeExternalType by remember { mutableStateOf("bank_account") }
    var stripeLabel by remember { mutableStateOf("") }
    var stripeAccountOrCardDigits by remember { mutableStateOf("") }
    var stripeCountryCode by remember { mutableStateOf("US") }

    val quickCurrencies = remember {
        listOf("USD", "EUR", "GBP", "CAD", "AUD", "CHF", "JPY", "SGD")
    }
    val liveIbanCheck = remember(ibanOrAccount) {
        IbanBicValidator.validateIban(ibanOrAccount)
    }
    val liveBicCheck = remember(swiftBic, liveIbanCheck.countryCode) {
        IbanBicValidator.validateBic(swiftBic, expectedCountryCode = liveIbanCheck.countryCode)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .testTag("add_payout_destination_dialog"),
            color = CleanSurface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, CleanBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CleanPrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = CleanPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.add_payout_destination_title),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = CleanTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.add_payout_destination_subtitle),
                                fontSize = 11.sp,
                                color = CleanTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("add_dest_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close add destination dialog",
                            tint = CleanTextSecondary
                        )
                    }
                }

                HorizontalDivider(color = CleanBorderSubtle)

                // Rail Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PAYOUT RAIL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CleanTextMuted,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DestinationRailPill(
                            label = "Bank Wire",
                            icon = Icons.Default.AccountBalance,
                            selected = selectedMethod == PayoutMethodType.BANK_WIRE,
                            accentSecondary = false,
                            onClick = {
                                validationError = null
                                selectedMethod = PayoutMethodType.BANK_WIRE
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_dest_method_wire")
                        )
                        DestinationRailPill(
                            label = "PayPal",
                            icon = Icons.Default.Payments,
                            selected = selectedMethod == PayoutMethodType.PAYPAL,
                            accentSecondary = false,
                            onClick = {
                                validationError = null
                                selectedMethod = PayoutMethodType.PAYPAL
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_dest_method_paypal")
                        )
                        DestinationRailPill(
                            label = "Stripe Acct",
                            icon = Icons.Default.Bolt,
                            selected = selectedMethod == PayoutMethodType.STRIPE_PAYOUT,
                            accentSecondary = true,
                            onClick = {
                                validationError = null
                                selectedMethod = PayoutMethodType.STRIPE_PAYOUT
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_dest_method_stripe")
                        )
                    }
                }

                // Validation error banner
                if (!validationError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CleanDangerContainer,
                        border = BorderStroke(1.dp, CleanDanger.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_dest_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Validation error",
                                tint = CleanDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = validationError.orEmpty(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = CleanDanger
                            )
                        }
                    }
                }

                // Shared Nickname field
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Account Nickname (Optional)") },
                    placeholder = { Text("e.g., Treasury Checking, Euro Ops") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_dest_nickname_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CleanPrimary,
                        unfocusedBorderColor = CleanBorder
                    )
                )

                // Settlement Currency selector pills
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SETTLEMENT CURRENCY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CleanTextMuted,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickCurrencies.forEach { code ->
                            val isSelected = selectedCurrencyCode == code
                            Surface(
                                onClick = { selectedCurrencyCode = code },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) CleanPrimaryContainer else CleanSurfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) CleanPrimary else CleanBorderSubtle),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .testTag("add_dest_currency_$code")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CurrencyCoinEmblem(
                                        currencyCode = code,
                                        size = 22.dp,
                                        selected = isSelected
                                    )
                                    Text(
                                        text = code,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CleanPrimary else CleanTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Rail-specific form fields
                when (selectedMethod) {
                    PayoutMethodType.BANK_WIRE -> {
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = {
                                bankName = it
                                validationError = null
                            },
                            label = { Text("Bank Name *") },
                            placeholder = { Text("e.g., Deutsche Bank AG") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_bank_name_input")
                        )
                        OutlinedTextField(
                            value = accountHolder,
                            onValueChange = {
                                accountHolder = it
                                validationError = null
                            },
                            label = { Text("Account Holder Name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_account_holder_input")
                        )
                        OutlinedTextField(
                            value = ibanOrAccount,
                            onValueChange = {
                                ibanOrAccount = it
                                validationError = null
                            },
                            label = { Text("IBAN or Account Number *") },
                            isError = ibanOrAccount.isNotBlank() && !liveIbanCheck.isValid,
                            supportingText = if (ibanOrAccount.isNotBlank()) {
                                {
                                    Text(
                                        text = if (liveIbanCheck.isValid) {
                                            "Valid ${liveIbanCheck.countryCode ?: ""} IBAN (MOD-97 passed)"
                                        } else {
                                            liveIbanCheck.errorMessage.orEmpty()
                                        },
                                        fontSize = 10.sp,
                                        color = if (liveIbanCheck.isValid) CleanSuccess else CleanDanger
                                    )
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_iban_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = swiftBic,
                                onValueChange = {
                                    swiftBic = it.uppercase()
                                    validationError = null
                                },
                                label = { Text("SWIFT / BIC *") },
                                isError = swiftBic.isNotBlank() && !liveBicCheck.isValid,
                                supportingText = if (swiftBic.isNotBlank()) {
                                    {
                                        Text(
                                            text = if (liveBicCheck.isValid) {
                                                "Valid ISO 9362 BIC"
                                            } else {
                                                liveBicCheck.errorMessage.orEmpty()
                                            },
                                            fontSize = 10.sp,
                                            color = if (liveBicCheck.isValid) CleanSuccess else CleanDanger
                                        )
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_dest_swift_input")
                            )
                            OutlinedTextField(
                                value = routingNumber,
                                onValueChange = {
                                    routingNumber = it
                                    validationError = null
                                },
                                label = { Text("Routing #") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_dest_routing_input")
                            )
                        }
                        liveBicCheck.suggestedFix?.let { suggestedBic ->
                            OutlinedButton(
                                onClick = {
                                    swiftBic = suggestedBic
                                    validationError = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CleanDanger),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CleanDanger),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("add_dest_fix_bic_button")
                            ) {
                                Text(
                                    text = "Fix BIC → $suggestedBic",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bankCountry,
                            onValueChange = { bankCountry = it },
                            label = { Text("Bank Country") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_country_input")
                        )
                    }

                    PayoutMethodType.PAYPAL -> {
                        OutlinedTextField(
                            value = paypalEmail,
                            onValueChange = {
                                paypalEmail = it
                                validationError = null
                            },
                            label = { Text("PayPal Email or PayPal.Me *") },
                            placeholder = { Text("merchant@company.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_paypal_email_input")
                        )
                        OutlinedTextField(
                            value = paypalRecipient,
                            onValueChange = {
                                paypalRecipient = it
                                validationError = null
                            },
                            label = { Text("Recipient Full Name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_paypal_recipient_input")
                        )
                        OutlinedTextField(
                            value = paypalMeHandle,
                            onValueChange = { paypalMeHandle = it },
                            label = { Text("PayPal.Me / Phone (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_paypal_handle_input")
                        )
                    }

                    PayoutMethodType.STRIPE_PAYOUT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isBank = stripeExternalType == "bank_account"
                            Surface(
                                onClick = { stripeExternalType = "bank_account" },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isBank) CleanSecondaryContainer else CleanSurfaceVariant,
                                border = BorderStroke(1.dp, if (isBank) CleanSecondary else CleanBorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_dest_stripe_type_bank")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = if (isBank) CleanSecondary else CleanTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Bank Account",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBank) CleanSecondary else CleanTextPrimary
                                    )
                                }
                            }

                            val isCard = stripeExternalType == "card"
                            Surface(
                                onClick = { stripeExternalType = "card" },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCard) CleanSecondaryContainer else CleanSurfaceVariant,
                                border = BorderStroke(1.dp, if (isCard) CleanSecondary else CleanBorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_dest_stripe_type_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CreditCard,
                                        contentDescription = null,
                                        tint = if (isCard) CleanSecondary else CleanTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Debit Card",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCard) CleanSecondary else CleanTextPrimary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = stripeLabel,
                            onValueChange = {
                                stripeLabel = it
                                validationError = null
                            },
                            label = {
                                Text(if (stripeExternalType == "card") "Card Brand / Issuer *" else "Bank Name *")
                            },
                            placeholder = {
                                Text(if (stripeExternalType == "card") "e.g., Visa Debit" else "e.g., Mercury Business")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_dest_stripe_label_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = stripeAccountOrCardDigits,
                                onValueChange = {
                                    stripeAccountOrCardDigits = it
                                    validationError = null
                                },
                                label = { Text("Last 4 or Stripe ID *") },
                                placeholder = { Text("4242 or ba_...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("add_dest_stripe_number_input")
                            )
                            OutlinedTextField(
                                value = stripeCountryCode,
                                onValueChange = { stripeCountryCode = it.take(2).uppercase() },
                                label = { Text("Country") },
                                placeholder = { Text("US") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .testTag("add_dest_stripe_country_input")
                            )
                        }
                    }
                }

                // Set as active switch row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CleanSurfaceSecondary,
                    border = BorderStroke(1.dp, CleanBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { setAsActive = !setAsActive }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set as active destination",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CleanTextPrimary
                            )
                            Text(
                                text = "Select this account immediately for payouts",
                                fontSize = 11.sp,
                                color = CleanTextSecondary
                            )
                        }
                        Switch(
                            checked = setAsActive,
                            onCheckedChange = { setAsActive = it },
                            modifier = Modifier.testTag("add_dest_set_active_switch")
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CleanBorder),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("add_dest_cancel_button")
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CleanTextSecondary
                        )
                    }

                    Button(
                        onClick = {
                            val result = when (selectedMethod) {
                                PayoutMethodType.BANK_WIRE -> viewModel.addBankWireDestination(
                                    nickname = nickname,
                                    bankName = bankName,
                                    accountHolderName = accountHolder,
                                    accountNumberOrIban = ibanOrAccount,
                                    swiftBic = swiftBic,
                                    routingNumber = routingNumber,
                                    country = bankCountry,
                                    currencyCode = selectedCurrencyCode,
                                    setAsActive = setAsActive
                                )
                                PayoutMethodType.PAYPAL -> viewModel.addPayPalDestination(
                                    nickname = nickname,
                                    paypalEmailOrId = paypalEmail,
                                    recipientName = paypalRecipient,
                                    phoneOrPaypalMe = paypalMeHandle,
                                    currencyCode = selectedCurrencyCode,
                                    setAsActive = setAsActive
                                )
                                PayoutMethodType.STRIPE_PAYOUT -> viewModel.addStripeExternalDestination(
                                    nickname = nickname,
                                    institutionOrBrand = stripeLabel,
                                    accountType = stripeExternalType,
                                    accountOrCardNumber = stripeAccountOrCardDigits,
                                    currencyCode = selectedCurrencyCode,
                                    countryCode = stripeCountryCode,
                                    setAsActive = setAsActive
                                )
                            }
                            when (result) {
                                is AddPayoutDestinationResult.Success -> {
                                    Toast.makeText(
                                        context,
                                        "Added ${result.destination.label}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onDestinationAdded(result.destination)
                                    onDismiss()
                                }
                                is AddPayoutDestinationResult.ValidationError -> {
                                    validationError = result.message
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedMethod == PayoutMethodType.STRIPE_PAYOUT) CleanSecondary else CleanPrimary
                        ),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("add_dest_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.save_destination_cta),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CleanOnPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationRailPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentSecondary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = if (accentSecondary) CleanSecondaryContainer else CleanPrimaryContainer
    val activeAccent = if (accentSecondary) CleanSecondary else CleanPrimary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeBg else CleanSurfaceVariant,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeAccent else CleanBorderSubtle),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeAccent else CleanTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) activeAccent else CleanTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable horizontal switcher for saved payout destinations + "+ Add Destination" action.
 */
@Composable
fun SavedPayoutDestinationsStrip(
    destinations: List<SavedPayoutDestination>,
    selectedDestinationId: String,
    onSelectDestination: (SavedPayoutDestination) -> Unit,
    onAddDestinationClick: () -> Unit,
    onRemoveDestination: ((SavedPayoutDestination) -> Unit)? = null,
    scopeTag: String = "saved_dest",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED PAYOUT DESTINATIONS (${destinations.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CleanTextMuted,
                letterSpacing = 0.6.sp
            )

            OutlinedButton(
                onClick = onAddDestinationClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CleanPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${scopeTag}_add_destination_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add payout destination",
                    tint = CleanPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.add_payout_destination_cta),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CleanPrimary
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            destinations.forEach { dest ->
                val isSelected = dest.id == selectedDestinationId
                val isStripe = dest.method == PayoutMethodType.STRIPE_PAYOUT
                val activeBorder = if (isStripe) CleanSecondary else CleanPrimary
                val activeBg = if (isStripe) CleanSecondaryContainer else CleanPrimaryContainer

                Surface(
                    onClick = { onSelectDestination(dest) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) activeBg else CleanSurfaceVariant,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) activeBorder else CleanBorderSubtle),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("${scopeTag}_chip_${dest.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyCoinEmblem(
                            currencyCode = dest.currencyCode,
                            size = 26.dp,
                            selected = isSelected
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = dest.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) activeBorder else CleanTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Active destination",
                                        tint = activeBorder,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = dest.subtitleSummary(),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CleanTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onRemoveDestination != null && destinations.size > 1 && !dest.id.startsWith("dest_default_")) {
                            IconButton(
                                onClick = { onRemoveDestination(dest) },
                                modifier = Modifier.testTag("${scopeTag}_remove_${dest.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove ${dest.label}",
                                    tint = CleanTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
