package com.bnbcemilan.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.Catalog
import com.bnbcemilan.app.domain.VariantPick
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.VariantOption
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Sheet pilih variasi (port openVariant/updateVariantButton). Semua grup wajib dipilih; tombol aktif
 * hanya bila lengkap. [onConfirm] menerima optionId gabungan ("goreng+pedas").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VariantSheet(
    product: Product,
    catalog: Catalog,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = product.variantGroups
    val multi = groups.size > 1
    val selected = remember(product.id) { mutableStateListOf<String?>().apply { repeat(groups.size) { add(null) } } }
    val choice = VariantPick.choice(selected)
    val valid = choice != null && catalog.option(product, choice) != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BnbColors.Cream,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(VariantPick.title(product), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep)
            Text(
                com.bnbcemilan.app.domain.MenuRules.displayName(product),
                fontSize = 14.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 2.dp),
            )
            val hint = VariantPick.hint(product)
            if (hint.isNotEmpty()) {
                Text(hint, fontSize = 13.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 8.dp))
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                groups.forEachIndexed { gi, g ->
                    if (multi) {
                        Text(
                            g.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Dark,
                            modifier = Modifier.padding(top = if (gi == 0) 4.dp else 10.dp, bottom = 2.dp),
                        )
                    }
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        g.options.forEach { o ->
                            OptionRow(
                                option = o,
                                // Harga hanya ditampilkan bila opsi punya harga sendiri (grup tunggal), sama dengan web.
                                showPrice = o.price != null,
                                selected = selected.getOrNull(gi) == o.id,
                                onSelect = { if (gi < selected.size) selected[gi] = o.id },
                            )
                        }
                    }
                }
            }
            BnbButton(
                text = VariantPick.buttonText(catalog, product, selected),
                onClick = { if (valid) choice?.let(onConfirm) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OptionRow(option: VariantOption, showPrice: Boolean, selected: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) Color(0xFFFFF8EC) else BnbColors.White, shape)
            .border(2.dp, if (selected) BnbColors.Orange else BnbColors.Line, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        option.icon?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 26.sp) }
        Text(option.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = BnbColors.Dark, modifier = Modifier.weight(1f))
        if (showPrice) {
            Text(Money.formatRp(option.price ?: 0L), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = BnbColors.Olive)
        }
        Box(
            Modifier
                .size(24.dp)
                .background(if (selected) BnbColors.Orange else Color.Transparent, CircleShape)
                .border(2.dp, if (selected) BnbColors.Orange else Color(0xFFCFC7B8), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text("✓", color = BnbColors.White, fontSize = 14.sp, lineHeight = 14.sp)
        }
    }
}
