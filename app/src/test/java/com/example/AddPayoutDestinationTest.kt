package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.ui.AddPayoutDestinationDialog
import com.example.ui.AddPayoutDestinationResult
import com.example.ui.GlobalMarketViewModel
import com.example.ui.OwnerPayoutSectionView
import com.example.ui.PayoutMethodType
import com.example.ui.StripeDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class AddPayoutDestinationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: TransactionRepository
    private lateinit var viewModel: GlobalMarketViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(
            transactionDao = db.transactionDao(),
            transactionLogDao = db.transactionLogDao(),
            scannedProductDao = db.scannedProductDao(),
            transactionHistoryDao = db.transactionHistoryDao(),
            salesTerminalDao = db.salesTerminalDao(),
            inventoryProductDao = db.inventoryProductDao(),
            salesTransactionDao = db.salesTransactionDao(),
            payoutWireDao = db.payoutWireDao()
        )
        viewModel = GlobalMarketViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun viewModel_defaultPayoutDestinationUsesConfiguredIngIbanAndBic() {
        val config = viewModel.payoutConfig.value
        assertEquals(PayoutMethodType.BANK_WIRE, config.selectedMethod)
        assertEquals("Jürgen Paul Westerveld", config.bankWire.accountHolderName)
        assertEquals("NL43INGB0006372146", config.bankWire.accountNumberOrIban)
        assertEquals("INGBLA2XXX", config.bankWire.swiftBic)
        assertEquals("dest_default_ing", viewModel.selectedSavedDestinationId.value)

        // Switching to PayPal and calling useIbanAsPayoutDestination restores the IBAN destination
        viewModel.selectPayoutMethod(PayoutMethodType.PAYPAL)
        assertEquals(PayoutMethodType.PAYPAL, viewModel.payoutConfig.value.selectedMethod)

        viewModel.useIbanAsPayoutDestination()
        assertEquals(PayoutMethodType.BANK_WIRE, viewModel.payoutConfig.value.selectedMethod)
        assertEquals("NL43INGB0006372146", viewModel.payoutConfig.value.bankWire.accountNumberOrIban)
        assertEquals("INGBLA2XXX", viewModel.payoutConfig.value.bankWire.swiftBic)
        assertEquals("Jürgen Paul Westerveld", viewModel.payoutConfig.value.bankWire.accountHolderName)
    }

    @Test
    fun viewModel_addBankWirePayPalAndStripeDestinations_updatesActiveAndList() {
        val initialCount = viewModel.savedPayoutDestinations.value.size
        assertEquals(2, initialCount)

        // 1. Validation rejects invalid bank wire
        val invalidWire = viewModel.addBankWireDestination(
            nickname = "Bad Wire",
            bankName = "",
            accountHolderName = "Jane Doe",
            accountNumberOrIban = "123",
            swiftBic = "DEUT"
        )
        assertTrue(invalidWire is AddPayoutDestinationResult.ValidationError)
        assertEquals(initialCount, viewModel.savedPayoutDestinations.value.size)

        // 2. Add valid Bank Wire destination
        val wireResult = viewModel.addBankWireDestination(
            nickname = "Frankfurt Ops",
            bankName = "Deutsche Bank AG",
            accountHolderName = "Jane Doe",
            accountNumberOrIban = "DE89 3704 0044 0532 0130 00",
            swiftBic = "DEUTDEDDFXX",
            routingNumber = "37040044",
            country = "Germany",
            currencyCode = "EUR",
            setAsActive = true
        )
        assertTrue(wireResult is AddPayoutDestinationResult.Success)
        val wireDest = (wireResult as AddPayoutDestinationResult.Success).destination
        assertEquals(initialCount + 1, viewModel.savedPayoutDestinations.value.size)
        assertEquals(wireDest.id, viewModel.selectedSavedDestinationId.value)
        assertEquals(PayoutMethodType.BANK_WIRE, viewModel.payoutConfig.value.selectedMethod)
        assertEquals("Deutsche Bank AG", viewModel.payoutConfig.value.bankWire.bankName)
        assertEquals("DE89370400440532013000", viewModel.payoutConfig.value.bankWire.accountNumberOrIban)

        // 3. Add valid PayPal destination
        val ppResult = viewModel.addPayPalDestination(
            nickname = "UK PayPal Treasury",
            paypalEmailOrId = "treasury.uk@globalmarket.pro",
            recipientName = "GlobalMarket UK Ltd",
            currencyCode = "GBP",
            setAsActive = true
        )
        assertTrue(ppResult is AddPayoutDestinationResult.Success)
        val ppDest = (ppResult as AddPayoutDestinationResult.Success).destination
        assertEquals(PayoutMethodType.PAYPAL, viewModel.payoutConfig.value.selectedMethod)
        assertEquals("treasury.uk@globalmarket.pro", viewModel.payoutConfig.value.payPal.paypalEmailOrId)
        assertEquals(ppDest.id, viewModel.selectedSavedDestinationId.value)

        // 4. Add valid Stripe External Account destination
        val stripeResult = viewModel.addStripeExternalDestination(
            nickname = "Mercury USD Checking",
            institutionOrBrand = "Mercury Bank",
            accountType = "bank_account",
            accountOrCardNumber = "987654321",
            currencyCode = "USD",
            countryCode = "US",
            setAsActive = true
        )
        assertTrue(stripeResult is AddPayoutDestinationResult.Success)
        val stripeDest = (stripeResult as AddPayoutDestinationResult.Success).destination
        assertEquals(PayoutMethodType.STRIPE_PAYOUT, viewModel.payoutConfig.value.selectedMethod)
        assertTrue(viewModel.stripePayoutState.value.externalAccounts.any { it.label == "Mercury Bank" && it.last4 == "4321" })
        assertEquals(stripeDest.stripeExternalAccount?.id, viewModel.stripePayoutState.value.selectedDestinationId)

        // 5. Switch back to Bank Wire and remove Stripe destination
        viewModel.selectSavedPayoutDestination(wireDest.id)
        assertEquals(PayoutMethodType.BANK_WIRE, viewModel.payoutConfig.value.selectedMethod)
        assertTrue(viewModel.removePayoutDestination(stripeDest.id))
        assertFalse(viewModel.savedPayoutDestinations.value.any { it.id == stripeDest.id })
    }

    @Test
    fun addPayoutDestinationDialog_validatesAndSubmitsNewBankWire() {
        var dismissed = false
        composeTestRule.setContent {
            MyApplicationTheme {
                AddPayoutDestinationDialog(
                    viewModel = viewModel,
                    initialMethod = PayoutMethodType.BANK_WIRE,
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Submit empty shows validation error banner
        composeTestRule.onNodeWithTag("add_dest_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_dest_error_banner").assertIsDisplayed()
        assertFalse(dismissed)

        // Fill fields and submit
        composeTestRule.onNodeWithTag("add_dest_nickname_input").performScrollTo().performTextInput("Zurich Vault")
        composeTestRule.onNodeWithTag("add_dest_currency_CHF").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("add_dest_bank_name_input").performScrollTo().performTextInput("UBS Switzerland AG")
        composeTestRule.onNodeWithTag("add_dest_account_holder_input").performScrollTo().performTextInput("Lukas Meyer")
        composeTestRule.onNodeWithTag("add_dest_iban_input").performScrollTo().performTextInput("CH9300762011623852957")
        composeTestRule.onNodeWithTag("add_dest_swift_input").performScrollTo().performTextInput("UBSWCHZH80A")
        composeTestRule.onNodeWithTag("add_dest_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(dismissed)
        assertTrue(viewModel.savedPayoutDestinations.value.any { it.label == "Zurich Vault" && it.currencyCode == "CHF" })
        assertEquals("UBS Switzerland AG", viewModel.payoutConfig.value.bankWire.bankName)
    }

    @Test
    fun ownerPayoutAndStripeDashboard_openAddPayoutDestinationDialog() {
        composeTestRule.setContent {
            MyApplicationTheme {
                OwnerPayoutSectionView(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payout_hub_btn_add_destination").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("add_payout_destination_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("add_payout_destination_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_dest_close_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun stripeDashboard_externalAccountsSectionOpensAddDestinationDialog() {
        composeTestRule.setContent {
            MyApplicationTheme {
                StripeDashboardScreen(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("stripe_dashboard_screen")
            .performScrollToNode(hasTestTag("stripe_ui_description_input"))
        composeTestRule.onNodeWithTag("stripe_ui_dest_add_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("add_payout_destination_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("add_payout_destination_dialog").assertIsDisplayed()
    }

    @Test
    fun payoutDisbursementModal_opensAddDestinationDialogAndAddsPayPal() {
        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.PayoutDisbursementModal(
                    viewModel = viewModel,
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_saved_dest_add_destination_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule.onAllNodesWithTag("add_payout_destination_dialog").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("add_dest_method_paypal").performClick()
        composeTestRule.onNodeWithTag("add_dest_paypal_email_input").performScrollTo().performTextInput("payouts@acme.io")
        composeTestRule.onNodeWithTag("add_dest_paypal_recipient_input").performScrollTo().performTextInput("Acme Corp")
        composeTestRule.onNodeWithTag("add_dest_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(PayoutMethodType.PAYPAL, viewModel.payoutConfig.value.selectedMethod)
        assertEquals("payouts@acme.io", viewModel.payoutConfig.value.payPal.paypalEmailOrId)
    }
}
