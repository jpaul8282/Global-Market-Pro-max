package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ValidatedBankDestinationEntity
import com.example.ui.theme.CleanBorder
import com.example.ui.theme.CleanBorderSubtle
import com.example.ui.theme.CleanPrimary
import com.example.ui.theme.CleanPrimaryContainer
import com.example.ui.theme.CleanSuccess
import com.example.ui.theme.CleanSuccessContainer
import com.example.ui.theme.CleanSurfaceSecondary
import com.example.ui.theme.CleanSurfaceVariant
import com.example.ui.theme.CleanTextMuted
import com.example.ui.theme.CleanTextPrimary
import com.example.ui.theme.CleanTextSecondary

/**
 * Reusable local Room-backed history strip for quickly selecting or managing
 * previously validated IBAN & SWIFT/BIC payout destinations.
 */
@Composable
fun ValidatedIbanBicHistorySection(
    history: List<ValidatedBankDestinationEntity>,
    activeIban: String,
    activeBic: String,
    onSelectDestination: (ValidatedBankDestinationEntity) -> Unit,
    onDeleteDestination: (ValidatedBankDestinationEntity) -> Unit,
    canSaveCurrent: Boolean = false,
    onSaveCurrentClick: (() -> Unit)? = null,
    onClearHistory: (() -> Unit)? = null,
    scopeTag: String = "iban_history",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${scopeTag}_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Local IBAN history",
                    tint = CleanPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "VALIDATED IBAN & BIC HISTORY (${history.size})",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CleanTextMuted,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canSaveCurrent && onSaveCurrentClick != null) {
                    OutlinedButton(
                        onClick = onSaveCurrentClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CleanPrimary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${scopeTag}_save_current_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Save current IBAN and BIC to local history",
                            tint = CleanPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Save Current",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CleanPrimary
                        )
                    }
                }
                if (history.isNotEmpty() && onClearHistory != null) {
                    TextButton(
                        onClick = onClearHistory,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${scopeTag}_clear_button")
                    ) {
                        Text(
                            text = "Clear",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CleanTextSecondary
                        )
                    }
                }
            }
        }

        if (history.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CleanSurfaceSecondary,
                border = BorderStroke(1.dp, CleanBorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${scopeTag}_empty_state")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "No saved IBAN history yet",
                        tint = CleanTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "No validated IBAN/BIC destinations saved locally yet. Validate or complete a Bank Wire payout to store it here for 1-tap selection.",
                        fontSize = 11.sp,
                        color = CleanTextSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                history.forEach { item ->
                    val isSelected = item.iban.equals(activeIban, ignoreCase = true) &&
                        item.swiftBic.equals(activeBic, ignoreCase = true)

                    Surface(
                        onClick = { onSelectDestination(item) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) CleanPrimaryContainer else CleanSurfaceVariant,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) CleanPrimary else CleanBorder
                        ),
                        modifier = Modifier
                            .widthIn(min = 220.dp, max = 300.dp)
                            .defaultMinSize(minHeight = 64.dp)
                            .testTag("${scopeTag}_item_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CurrencyCoinEmblem(
                                currencyCode = item.currencyCode,
                                size = 28.dp,
                                selected = isSelected
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = item.label.ifBlank { item.bankName },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CleanPrimary else CleanTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CleanSuccessContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Validated",
                                                tint = CleanSuccess,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = if (item.usageCount > 1) "${item.usageCount}×" else "OK",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CleanSuccess
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = item.accountHolderName,
                                    fontSize = 11.sp,
                                    color = CleanTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = "${item.iban} • ${item.swiftBic}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) CleanPrimary else CleanTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onDeleteDestination(item) },
                                modifier = Modifier.testTag("${scopeTag}_delete_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove ${item.label} from local history",
                                    tint = CleanTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
