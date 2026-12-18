package hu.zestyzotan.solar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.zestyzotan.solar.ui.HistoryScreen
import hu.zestyzotan.solar.ui.LiveScreen
import hu.zestyzotan.solar.ui.MainViewModel
import hu.zestyzotan.solar.ui.MeasureScreen
import hu.zestyzotan.solar.ui.SolarTheme

private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    LIVE(R.string.tab_live, R.drawable.ic_live),
    MEASURE(R.string.tab_measure, R.drawable.ic_sun),
    HISTORY(R.string.tab_history, R.drawable.ic_list),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolarTheme {
                val vm: MainViewModel = viewModel()
                var selected by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            Tab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = selected == tab.ordinal,
                                    onClick = { selected = tab.ordinal },
                                    icon = { Icon(painterResource(tab.icon), null) },
                                    label = { Text(stringResource(tab.label)) },
                                )
                            }
                        }
                    },
                ) { padding ->
                    val m = Modifier.padding(padding)
                    when (Tab.entries[selected]) {
                        Tab.LIVE -> LiveScreen(vm.sensor, m)
                        Tab.MEASURE -> MeasureScreen(vm, m)
                        Tab.HISTORY -> HistoryScreen(vm, m)
                    }
                }
            }
        }
    }
}
