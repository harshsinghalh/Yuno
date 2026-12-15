package com.yuno

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SakugaFrameStressTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()

    /** Save actual frames of the production impact layer and selection reaction.
     * The clock is manually stepped, so these are not idle screenshot substitutes.
     */
    @Test fun captureInteractionBeatsAndVerifySettle() {
        var glass by mutableStateOf(false)
        var selected by mutableStateOf(false)
        var clicks=0
        val oldGlass=LiquidGlassSetting.enabled
        val oldMode=ThemeSettings.mode
        val oldLevel=SakugaDesign.level
        val oldEffects=SakugaDesign.Effect.entries.associateWith(SakugaDesign::enabled)
        try {
            rule.runOnUiThread {
                SakugaDesign.selectLevel(1)
                SakugaDesign.Effect.entries.forEach{SakugaDesign.setEnabled(it,true)}
            }
            rule.setContent {
                YunoTheme {
                    CompositionLocalProvider(LocalLiquidGlassEnabled provides glass) {
                        SakugaImpactHost {
                            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
                                horizontalAlignment=Alignment.CenterHorizontally) {
                                Spacer(Modifier.height(80.dp))
                                Box(Modifier.size(100.dp,54.dp).testTag("impact")
                                    .sakugaInkSurface(RoundedCornerShape(14.dp)).pressable {clicks++},
                                    contentAlignment=Alignment.Center) {Text("Impact")}
                                Spacer(Modifier.height(80.dp))
                                SakugaSelectionRow("Check",selected,modifier=Modifier.testTag("frame-check")){selected=!selected}
                                SakugaFold(selected) { Text("Description",Modifier.padding(12.dp)) }
                            }
                        }
                    }
                }
            }
            rule.mainClock.autoAdvance=false
            for(g in listOf(false,true)) for(d in listOf(false,true)) {
                rule.runOnUiThread {
                    glass=g;LiquidGlassSetting.set(g);ThemeSettings.chooseMode(if(d)"dark" else "light")
                    selected=false;clicks=0
                }
                rule.mainClock.advanceTimeBy(1000)
                val mode=(if(g)"glass" else "ink")+"-"+(if(d)"dark" else "light")
                val baseline=frame("frame-"+mode+"-impact-000")
                rule.onNodeWithTag("impact").performTouchInput { click() }
                var last=0L
                var distinct=false
                for(t in listOf(48L,112L,240L,400L,800L)) {
                    rule.mainClock.advanceTimeBy(t-last)
                    last=t
                    val img=frame("frame-"+mode+"-impact-"+t.toString().padStart(3,'0'))
                    if(t<=240 && !baseline.sameAs(img)) distinct=true
                    if(t==800L) assertTrue("Rest after impact "+mode,baseline.sameAs(img))
                }
                assertTrue("Impact changes real pixels in "+mode,distinct)
                rule.runOnIdle{assertEquals(1,clicks)}
                rule.onNodeWithTag("frame-check").performTouchInput{click()}
                last=0L
                for(t in listOf(48L,112L,240L,400L,800L)) {
                    rule.mainClock.advanceTimeBy(t-last);last=t
                    frame("frame-"+mode+"-check-"+t.toString().padStart(3,'0'))
                }
                rule.onNodeWithTag("frame-check").assertIsOn()
                rule.onNodeWithText("Description").assertIsDisplayed()
                rule.onNodeWithTag("frame-check").performTouchInput{click()}
                rule.mainClock.advanceTimeBy(800)
                rule.onNodeWithTag("frame-check").assertIsOff()
                rule.onNodeWithText("Description").assertDoesNotExist()
            }
        } finally {
            rule.mainClock.autoAdvance=true
            rule.runOnUiThread {
                LiquidGlassSetting.set(oldGlass);ThemeSettings.chooseMode(oldMode)
                SakugaDesign.selectLevel(oldLevel.ordinal)
                oldEffects.forEach{(effect,on)->SakugaDesign.setEnabled(effect,on)}
            }
        }
    }

    /** Test the production queue drag handle against a real LazyColumn.
     * This tests its UI contract, not live Media3 playlist playback.
     */
    @Test fun queueHandleDragCommitsOnce() {
        var ids by mutableStateOf(listOf("A","B","C","D","E"))
        var calls=0
        rule.setContent {
            YunoTheme {
                val state=rememberLazyListState()
                LazyColumn(Modifier.fillMaxSize(),state=state) {
                    items(ids.size,key={ids[it]}) { i ->
                        Row(Modifier.fillMaxWidth().height(64.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(ids[i],Modifier.weight(1f))
                            Box(Modifier.testTag("handle-"+ids[i])) {
                                SakugaQueueHandle(i,ids,state,true) {from,to,expected->
                                    if(ids==expected && from!=to) {
                                        calls++
                                        ids=ids.toMutableList().apply { add(to,removeAt(from)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val a=rule.onNodeWithTag("handle-A",useUnmergedTree=true)
        a.performTouchInput { swipe(center,center+Offset(0f,height*3f),durationMillis=420) }
        rule.runOnIdle {
            assertEquals("Exactly one reorder at drop",1,calls)
            assertTrue("Dragged item moved down",ids.indexOf("A")>0)
            assertEquals(setOf("A","B","C","D","E"),ids.toSet())
        }
        frame("frame-queue-reordered")
    }

    private fun frame(name:String):Bitmap {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap=rule.onRoot().captureToImage().asAndroidBitmap()
        File(context.filesDir,"sakuga-"+name+".png").outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))
        }
        return bitmap
    }
}
