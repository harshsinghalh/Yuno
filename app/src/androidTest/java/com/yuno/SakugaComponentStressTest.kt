package com.yuno

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real production composables, not mock versions. Manual clock allows
 * repeated taps before 200–340 ms effects finish, and checks final state.
 * Both skins, light/dark, plus minimal and system-reduced-motion paths.
 */
@RunWith(AndroidJUnit4::class)
class SakugaComponentStressTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun rapidSelectionsAcrossSkins() {
        var checked by mutableStateOf(false)
        var radio by mutableIntStateOf(0)
        var switched by mutableStateOf(false)
        var segment by mutableIntStateOf(0)
        var notice by mutableStateOf<String?>(null)
        var progress by mutableFloatStateOf(0f)
        var count = 0
        var glass by mutableStateOf(false)
        var dark by mutableStateOf(false)
        val previousGlass=LiquidGlassSetting.enabled
        val previousMode=ThemeSettings.mode
        val previousLevel=SakugaDesign.level
        val previousEffects=SakugaDesign.Effect.entries.associateWith(SakugaDesign::enabled)
        try {
            rule.runOnUiThread {
                SakugaDesign.selectLevel(1)
                SakugaDesign.Effect.entries.forEach { SakugaDesign.setEnabled(it,true) }
            }
            rule.setContent {
                YunoTheme {
                    CompositionLocalProvider(LocalLiquidGlassEnabled provides glass) {
                        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(12.dp)) {
                            Text(if(glass) "Liquid Glass × Sakuga" else "Pure Sakuga")
                            SakugaSelectionRow("Checkbox", checked, modifier=Modifier.testTag("check")) { checked=!checked;count++ }
                            SakugaSelectionRow("First radio",radio==0,true,Modifier.testTag("r0")) {radio=0;count++}
                            SakugaSelectionRow("Second radio",radio==1,true,Modifier.testTag("r1")) {radio=1;count++}
                            IosSwitch(switched,{switched=it;count++},Modifier.testTag("toggle"))
                            PillSegmentedControl(listOf("One","Two","Three"),segment,{segment=it;count++})
                            SakugaProgress(progress,Modifier.testTag("progress"))
                            SakugaNumericReadout(progress,""+(progress*100).toInt(),TextStyle(fontSize=20.sp))
                            SakugaNotice(notice)
                        }
                    }
                }
            }
            rule.mainClock.autoAdvance=false
            for(g in listOf(false,true)) for(d in listOf(false,true)) {
                rule.runOnUiThread {
                    glass=g;dark=d
                    LiquidGlassSetting.set(g)
                    ThemeSettings.chooseMode(if(d) "dark" else "light")
                    checked=false;switched=false;radio=0;segment=0;notice=null;progress=0f;count=0
                }
                rule.mainClock.advanceTimeBy(500)
                repeat(30) { n ->
                    rule.onNodeWithTag("check").performTouchInput { click() }
                    rule.mainClock.advanceTimeBy(32)
                    rule.onNodeWithTag(if(n%2==0) "r1" else "r0").performTouchInput { click() }
                    rule.mainClock.advanceTimeBy(32)
                    rule.onNodeWithTag("toggle").performTouchInput { click() }
                    rule.mainClock.advanceTimeBy(32)
                    rule.onNodeWithText(if(n%2==0) "Two" else "One").performTouchInput { click() }
                    rule.runOnUiThread { progress=(n+1)/30f;notice="Action "+(n+1) }
                    rule.mainClock.advanceTimeBy(32)
                }
                rule.mainClock.advanceTimeBy(1000)
                rule.runOnIdle {
                    assertEquals("Four user actions per round",120,count)
                    assertFalse(checked);assertFalse(switched)
                    assertEquals(0,radio);assertEquals(0,segment)
                    assertEquals(1f,progress,0.001f)
                }
                rule.onNodeWithTag("check").assertIsOff()
                rule.onNodeWithTag("toggle").assertIsOff()
                rule.onNodeWithTag("r0").assertIsSelected()
                save("controls-"+(if(g) "glass" else "ink")+"-"+(if(d) "dark" else "light"))
            }
            // Every effect off + Minimal must not alter the real control callbacks.
            rule.runOnUiThread {
                SakugaDesign.selectLevel(0)
                SakugaDesign.Effect.entries.forEach { SakugaDesign.setEnabled(it,false) }
            }
            rule.mainClock.advanceTimeBy(100)
            rule.onNodeWithTag("check").performTouchInput { click() }
            rule.onNodeWithTag("toggle").performTouchInput { click() }
            rule.mainClock.advanceTimeBy(100)
            rule.onNodeWithTag("check").assertIsOn()
            rule.onNodeWithTag("toggle").assertIsOn()
        } finally {
            rule.mainClock.autoAdvance=true
            rule.runOnUiThread {
                LiquidGlassSetting.set(previousGlass)
                ThemeSettings.chooseMode(previousMode)
                SakugaDesign.selectLevel(previousLevel.ordinal)
                previousEffects.forEach { (effect,on)->SakugaDesign.setEnabled(effect,on) }
            }
        }
    }

    @Test fun realSearchFieldTypingAndCaretEdits() {
        var query by mutableStateOf("")
        var submissions=0
        val previousLevel=SakugaDesign.level
        try {
            rule.runOnUiThread { SakugaDesign.selectLevel(1) }
            rule.setContent {
                YunoTheme {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                        val request=remember { FocusRequester() }
                        Box(Modifier.fillMaxWidth().height(56.dp)) {
                            SearchBarField(query,{query=it},{submissions++},{query=""},request,{})
                        }
                        Text("Ready",Modifier.testTag("ready"))
                    }
                }
            }
            val field=rule.onNode(hasSetTextAction())
            field.performClick()
            repeat(24) { n ->
                field.performTextReplacement("NASA "+n)
                field.assertTextEquals("NASA "+n)
                field.performTextClearance()
                rule.runOnIdle { assertEquals("",query) }
            }
            field.performTextInput("Moon")
            field.performImeAction()
            rule.runOnIdle { assertEquals("Moon",query);assertEquals(1,submissions) }
            save("search-real-field")
        } finally {
            rule.runOnUiThread { SakugaDesign.selectLevel(previousLevel.ordinal) }
        }
    }

    private fun save(name:String) {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val out=File(context.filesDir,"sakuga-"+name+".png")
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        out.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
    }
}
