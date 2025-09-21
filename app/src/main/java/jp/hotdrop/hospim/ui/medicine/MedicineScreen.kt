package jp.hotdrop.hospim.ui.medicine

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import jp.hotdrop.hospim.ui.theme.HospimTheme

@Composable
fun MedicineScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // TODO
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicineScreenPreview() {
    HospimTheme {
        // TODO
    }
}
