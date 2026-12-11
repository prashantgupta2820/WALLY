package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.WallyCategory
import com.example.ui.theme.WallyCoral
import com.example.ui.theme.WallyDeepGreen
import com.example.ui.theme.WallyEmerald
import com.example.ui.theme.WallyForestGreen
import com.example.ui.theme.WallyGold
import com.example.ui.theme.WallyMint

data class CategoryStyle(
    val icon: ImageVector,
    val color: Color
)

fun categoryStyleFor(categoryName: String): CategoryStyle {
    return when (WallyCategory.fromRaw(categoryName)) {
        WallyCategory.FOOD -> CategoryStyle(Icons.Rounded.Restaurant, WallyGold)
        WallyCategory.GROCERIES -> CategoryStyle(Icons.Rounded.LocalGroceryStore, WallyEmerald)
        WallyCategory.TRANSPORT -> CategoryStyle(Icons.Rounded.DirectionsCar, Color(0xFF2B8A78))
        WallyCategory.BILLS -> CategoryStyle(Icons.Rounded.ReceiptLong, WallyCoral)
        WallyCategory.SHOPPING -> CategoryStyle(Icons.Rounded.ShoppingBag, Color(0xFFD97706))
        WallyCategory.HEALTH -> CategoryStyle(Icons.Rounded.Favorite, Color(0xFFDC4C64))
        WallyCategory.ENTERTAINMENT -> CategoryStyle(Icons.Rounded.Movie, Color(0xFF5C6BC0))
        WallyCategory.OTHER_EXPENSE -> CategoryStyle(Icons.Rounded.AccountBalanceWallet, WallyForestGreen)
        WallyCategory.SALARY -> CategoryStyle(Icons.Rounded.Payments, WallyDeepGreen)
        WallyCategory.FREELANCE -> CategoryStyle(Icons.Rounded.Work, WallyEmerald)
        WallyCategory.BONUS -> CategoryStyle(Icons.Rounded.CardGiftcard, WallyGold)
        WallyCategory.OTHER_INCOME -> CategoryStyle(Icons.Rounded.AccountBalanceWallet, WallyMint)
    }
}
