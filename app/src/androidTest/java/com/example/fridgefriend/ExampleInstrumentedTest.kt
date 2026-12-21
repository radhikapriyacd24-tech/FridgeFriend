package com.example.fridgefriend

import com.example.fridgefriend.data.account.LocalAccountStore
import com.example.fridgefriend.data.account.UserSessionStore
import com.example.fridgefriend.data.food.FoodDatabase
import com.example.fridgefriend.data.image.FoodImageDecoder
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import org.junit.Rule

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*
import org.hamcrest.Matchers.containsString
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import android.util.Log

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val permissions: GrantPermissionRule = GrantPermissionRule.grant(
        android.Manifest.permission.POST_NOTIFICATIONS,
        android.Manifest.permission.CAMERA
    )

    @Test
    fun foodModelHasNineMatchingLabelsAndRunsOnDevice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val labels = context.assets.open("food_labels.txt").bufferedReader().use { reader ->
            reader.readLines().map(String::trim).filter(String::isNotEmpty)
        }
        val modelAssets = listOf(
            "fridgefriend_food_model_large.tflite",
            "fridgefriend_food_model_efficientnet.tflite"
        )
        assertEquals("Both benchmarked models must ship", 2, modelAssets.size)
        val minimumConfidence = context.assets.open("food_model_config.txt")
            .bufferedReader().useLines { lines ->
                lines.first { it.startsWith("minimum_confidence=") }
                    .substringAfter('=').toFloat()
            }
        assertTrue(minimumConfidence in 0f..1f)

        val modelFourViewNanos = mutableListOf<LongArray>()
        modelAssets.forEach { modelAsset ->
            val modelBytes = context.assets.open(modelAsset).use { it.readBytes() }
            val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size).order(ByteOrder.nativeOrder())
            modelBuffer.put(modelBytes)
            modelBuffer.rewind()
            Interpreter(modelBuffer, Interpreter.Options().setNumThreads(2)).use { interpreter ->
                val input = interpreter.getInputTensor(0)
                val output = interpreter.getOutputTensor(0)
                assertEquals("Food labels must stay in model output order", 9, labels.size)
                assertEquals("Model output count must match its labels", labels.size, output.shape().last())
                assertEquals(DataType.FLOAT32, output.dataType())

                val inputBuffer = ByteBuffer.allocateDirect(input.numBytes()).order(ByteOrder.nativeOrder())
                when (input.dataType()) {
                    DataType.UINT8 -> repeat(input.numBytes()) { inputBuffer.put(0.toByte()) }
                    DataType.FLOAT32 -> repeat(input.numBytes() / Float.SIZE_BYTES) { inputBuffer.putFloat(0f) }
                    else -> fail("Unexpected food model input type: ${input.dataType()}")
                }
                inputBuffer.rewind()
                val predictions = Array(1) { FloatArray(labels.size) }
                interpreter.run(inputBuffer, predictions)
                assertEquals(labels.size, predictions[0].size)
                assertTrue("Model must return finite scores", predictions[0].all(Float::isFinite))
                assertTrue("Inference probabilities must sum to about one",
                    kotlin.math.abs(predictions[0].sum() - 1f) < 0.05f)

                modelFourViewNanos += LongArray(20) {
                    val start = android.os.SystemClock.elapsedRealtimeNanos()
                    repeat(4) {
                        inputBuffer.rewind()
                        interpreter.run(inputBuffer, predictions)
                    }
                    android.os.SystemClock.elapsedRealtimeNanos() - start
                }
            }
        }

        val ensembleMillis = LongArray(20) { sample ->
            modelFourViewNanos.sumOf { it[sample] } / 1_000_000
        }.sorted()
        Log.i(
            "FoodModelBenchmark",
            "two-model eight-view inference p50=${ensembleMillis[10]}ms " +
                "p95=${ensembleMillis[18]}ms"
        )
    }

    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.fridgefriend", appContext.packageName)
    }

    @Test
    fun settingsShowsAppearanceReminderAndSignOutControls() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = com.example.fridgefriend.data.settings.AppSettingsStore(context)
        settings.setTheme(com.example.fridgefriend.domain.settings.ThemeChoice.SYSTEM)
        settings.setExpiryRemindersEnabled(false)

        androidx.test.core.app.ActivityScenario.launch(SettingsActivity::class.java).use {
            onView(withId(R.id.radioThemeSystem)).check(matches(isChecked()))
            onView(withId(R.id.switchExpiryReminders)).check(matches(isNotChecked()))
            onView(withId(R.id.btnSettingsSignOut)).perform(scrollTo())
            onView(withId(R.id.btnSettingsSignOut)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun appTargetsTheLatestStableGooglePlayApi() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(36, appContext.applicationInfo.targetSdkVersion)
    }

    @Test
    fun userCanRegisterRejectBadLoginAndAddFoodWithValidatedExpiry() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val email = "asha-${System.currentTimeMillis()}@example.com"
        val foodName = "Milk-${System.currentTimeMillis()}"

        androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.btnGetStarted)).perform(click())
            onView(withId(R.id.tvSignUp)).perform(click())
            onView(withId(R.id.etName)).perform(replaceText("Asha Rao"))
            onView(withId(R.id.etSignEmail)).perform(replaceText(email))
            onView(withId(R.id.etSignPassword)).perform(replaceText("fridge-pass-123"))
            onView(withId(R.id.etConfirmPassword)).perform(replaceText("fridge-pass-123"))
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val loginMonitor = instrumentation.addMonitor(LoginActivity::class.java.name, null, false)
            onView(withId(R.id.btnRegister)).perform(click())
            val loginActivity = instrumentation.waitForMonitorWithTimeout(loginMonitor, 10_000)
            instrumentation.removeMonitor(loginMonitor)
            assertNotNull("Registration did not open the login screen", loginActivity)
            onView(withId(R.id.btnLogin)).check(matches(isDisplayed()))

            onView(withId(R.id.etEmail)).perform(replaceText(email))
            onView(withId(R.id.etPassword)).perform(replaceText("wrong-password"))
            onView(withId(R.id.btnLogin)).perform(click())
            android.os.SystemClock.sleep(1_000)
            onView(withId(R.id.btnLogin)).check(matches(isEnabled()))

            onView(withId(R.id.etPassword)).perform(replaceText("fridge-pass-123"))
            val homeMonitor = instrumentation.addMonitor(HomeActivity::class.java.name, null, false)
            onView(withId(R.id.btnLogin)).perform(click())
            val homeActivity = instrumentation.waitForMonitorWithTimeout(homeMonitor, 10_000)
            instrumentation.removeMonitor(homeMonitor)
            assertNotNull("Valid login did not open the home screen", homeActivity)
            onView(withId(R.id.btnAddFood)).perform(scrollTo(), click())
            onView(withId(R.id.etFoodName)).perform(replaceText(foodName))
            onView(withId(R.id.etQuantity)).perform(replaceText("2 liters"))
            onView(withId(R.id.etCategory)).perform(replaceText("Dairy"))
            onView(withId(R.id.etExpiry)).perform(replaceText("31/02/2027"))
            onView(withId(R.id.btnSaveFood)).perform(click())
            onView(withId(R.id.btnSaveFood)).check(matches(isDisplayed()))

            onView(withId(R.id.etExpiry)).perform(replaceText("30/12/2099"))
            onView(withId(R.id.btnSaveFood)).perform(click())
            onView(withId(R.id.txtTotalFood)).check(matches(isDisplayed()))
        }
        removeFoodCreatedByTest(appContext, foodName)
    }

    @Test
    fun separateLocalAccountsDoNotSeeEachOthersFood() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val foodName = "private-food-${System.currentTimeMillis()}"
        val firstEmail = "owner-one-${System.currentTimeMillis()}@example.test"
        val secondEmail = "owner-two-${System.currentTimeMillis()}@example.test"

        try {
            androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java).use {
                registerAndLogin("Owner One", firstEmail, "owner-one-pass")
                onView(withId(R.id.btnAddFood)).perform(scrollTo(), click())
                onView(withId(R.id.etFoodName)).perform(replaceText(foodName))
                onView(withId(R.id.etQuantity)).perform(replaceText("1"))
                onView(withId(R.id.etCategory)).perform(replaceText("Produce"))
                onView(withId(R.id.etExpiry)).perform(replaceText("31/12/2099"))
                onView(withId(R.id.btnSaveFood)).perform(click())
                onView(withText(containsString(foodName))).check(matches(isDisplayed()))

                onView(withId(R.id.btnSettings)).perform(scrollTo(), click())
                onView(withId(R.id.btnSettingsSignOut)).perform(scrollTo(), click())
                onView(withId(R.id.btnGetStarted)).check(matches(isDisplayed()))
                registerAndLogin("Owner Two", secondEmail, "owner-two-pass")
                onView(withText(containsString(foodName))).check(doesNotExist())
            }
        } finally {
            removeFoodCreatedByTest(context, foodName)
        }
    }

    private fun registerAndLogin(name: String, email: String, password: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        onView(withId(R.id.btnGetStarted)).perform(click())
        onView(withId(R.id.tvSignUp)).perform(click())
        onView(withId(R.id.etName)).perform(replaceText(name))
        onView(withId(R.id.etSignEmail)).perform(replaceText(email))
        onView(withId(R.id.etSignPassword)).perform(replaceText(password))
        onView(withId(R.id.etConfirmPassword)).perform(replaceText(password))

        val loginMonitor = instrumentation.addMonitor(LoginActivity::class.java.name, null, false)
        onView(withId(R.id.btnRegister)).perform(click())
        val loginActivity = instrumentation.waitForMonitorWithTimeout(loginMonitor, 10_000)
        instrumentation.removeMonitor(loginMonitor)
        assertNotNull("Registration did not open the login screen", loginActivity)

        onView(withId(R.id.etEmail)).perform(replaceText(email))
        onView(withId(R.id.etPassword)).perform(replaceText(password))
        val homeMonitor = instrumentation.addMonitor(HomeActivity::class.java.name, null, false)
        onView(withId(R.id.btnLogin)).perform(click())
        val homeActivity = instrumentation.waitForMonitorWithTimeout(homeMonitor, 10_000)
        instrumentation.removeMonitor(homeMonitor)
        assertNotNull("Valid login did not open the home screen", homeActivity)
    }

    @Test
    fun localAccountsRejectWrongPasswordsAndDuplicates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val accounts = LocalAccountStore(context)
        val email = "account-${System.currentTimeMillis()}@example.test"
        assertTrue(accounts.register(email, "a-strong-password", "Test User"))
        assertTrue(accounts.authenticate(email.uppercase(), "a-strong-password"))
        assertFalse(accounts.authenticate(email, "wrong-password"))
        assertFalse(accounts.register(email, "another-password", "Duplicate"))
    }

    @Test
    fun scannerCapturesWhenCameraIsAvailableAndKeepsGalleryFallback() {
        androidx.test.core.app.ActivityScenario.launch(CameraActivity::class.java).use { scenario ->
            onView(withId(R.id.txtResult)).check(matches(isDisplayed()))
            onView(withId(R.id.btnGallery)).check(matches(isEnabled()))

            val deadline = android.os.SystemClock.elapsedRealtime() + 15_000
            var cameraReady = false
            while (!cameraReady && android.os.SystemClock.elapsedRealtime() < deadline) {
                try {
                    onView(withId(R.id.btnCapture)).check(matches(isEnabled()))
                    cameraReady = true
                } catch (_: AssertionError) {
                    android.os.SystemClock.sleep(250)
                }
            }
            if (cameraReady) {
                onView(withId(R.id.btnCapture)).perform(click())
                val captureDeadline = android.os.SystemClock.elapsedRealtime() + 15_000
                var photoCaptured = false
                while (!photoCaptured && android.os.SystemClock.elapsedRealtime() < captureDeadline) {
                    try {
                        onView(withId(R.id.imgCapturedFood)).check(matches(isDisplayed()))
                        photoCaptured = true
                    } catch (_: AssertionError) {
                        android.os.SystemClock.sleep(250)
                    }
                }
                assertTrue("Captured photo was not shown", photoCaptured)
                scenario.onActivity { activity ->
                    val result = activity.findViewById<android.widget.TextView>(R.id.txtResult)
                        .text.toString()
                    assertTrue("Recognition returned an unexpected user message: $result",
                        result.startsWith("Possible match:") ||
                            result.startsWith("I couldn’t identify this confidently."))
                }
            } else {
                onView(withId(R.id.btnCapture)).check(matches(org.hamcrest.Matchers.not(isEnabled())))
                onView(withId(R.id.btnGallery)).check(matches(isEnabled()))
            }
        }
    }

    @Test
    fun galleryImageDecoderDownsamplesLargePhotosBeforeDisplayingThem() {
        val source = android.graphics.Bitmap.createBitmap(
            2400,
            1600,
            android.graphics.Bitmap.Config.ARGB_8888
        ).apply { eraseColor(android.graphics.Color.rgb(40, 120, 70)) }
        val encoded = java.io.ByteArrayOutputStream().use { output ->
            source.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, output)
            output.toByteArray()
        }
        source.recycle()

        val decoded = FoodImageDecoder.decode(maxDimension = 1024) {
            java.io.ByteArrayInputStream(encoded)
        }

        assertNotNull("Selected image could not be decoded", decoded)
        assertTrue("Decoded gallery image is too large", maxOf(decoded!!.width, decoded.height) <= 1024)
    }

    @Test
    fun scanButtonOpensCameraScreen() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val cameraMonitor = instrumentation.addMonitor(CameraActivity::class.java.name, null, false)
        val session = UserSessionStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val previousEmail = session.activeEmail()
        try {
            session.activate("scanner-test-${System.currentTimeMillis()}@example.test")
            androidx.test.core.app.ActivityScenario.launch(AddFoodActivity::class.java).use {
                onView(withId(R.id.btnScanFood)).perform(click())
                val cameraActivity = instrumentation.waitForMonitorWithTimeout(cameraMonitor, 10_000)
                instrumentation.removeMonitor(cameraMonitor)
                assertNotNull("Scan button did not open the camera screen", cameraActivity)
                instrumentation.runOnMainSync {
                    assertTrue(cameraActivity!!.findViewById<android.widget.Button>(R.id.btnGallery).isEnabled)
                    cameraActivity.finish()
                }
            }
        } finally {
            if (previousEmail == null) session.clear() else session.activate(previousEmail)
            instrumentation.removeMonitor(cameraMonitor)
        }
    }

    @Test
    fun expiryReminderIsOnlyMarkedOncePerFoodAndDate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val reminders = ExpiryReminderStore(context)
        val foodId = kotlin.random.Random.nextInt()
        assertFalse(reminders.wasSent(foodId, "30/12/2099"))
        reminders.markSent(foodId, "30/12/2099")
        assertTrue(reminders.wasSent(foodId, "30/12/2099"))
        assertFalse(reminders.wasSent(foodId, "31/12/2099"))
        assertFalse(reminders.wasSent(foodId + 1, "30/12/2099"))
    }

    private fun removeFoodCreatedByTest(context: android.content.Context, foodName: String) {
        kotlinx.coroutines.runBlocking {
            FoodDatabase.getDatabase(context).foodDao().getAllFood()
                .filter { it.foodName == foodName }
                .forEach { FoodDatabase.getDatabase(context).foodDao().deleteFood(it) }
        }
    }
}
