package com.lastro.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Ícones de categoria por chave estável (a chave é o que vai para o banco). */
object LastroIcons {
    val categories: Map<String, ImageVector> = linkedMapOf(
        "restaurant" to Icons.Rounded.Restaurant,
        "cart" to Icons.Rounded.ShoppingCart,
        "car" to Icons.Rounded.DirectionsCar,
        "home" to Icons.Rounded.Home,
        "bolt" to Icons.Rounded.Bolt,
        "health" to Icons.Rounded.LocalHospital,
        "school" to Icons.Rounded.School,
        "movie" to Icons.Rounded.Movie,
        "bag" to Icons.Rounded.ShoppingBag,
        "subs" to Icons.Rounded.Subscriptions,
        "flight" to Icons.Rounded.Flight,
        "pets" to Icons.Rounded.Pets,
        "cafe" to Icons.Rounded.LocalCafe,
        "game" to Icons.Rounded.SportsEsports,
        "fitness" to Icons.Rounded.FitnessCenter,
        "phone" to Icons.Rounded.PhoneAndroid,
        "wifi" to Icons.Rounded.Wifi,
        "gas" to Icons.Rounded.LocalGasStation,
        "clothes" to Icons.Rounded.Checkroom,
        "beauty" to Icons.Rounded.Spa,
        "kid" to Icons.Rounded.ChildCare,
        "party" to Icons.Rounded.Celebration,
        "book" to Icons.Rounded.AutoStories,
        "music" to Icons.Rounded.MusicNote,
        "tools" to Icons.Rounded.Build,
        "work" to Icons.Rounded.Work,
        "payments" to Icons.Rounded.Payments,
        "trending" to Icons.Rounded.Insights,
        "gift" to Icons.Rounded.CardGiftcard,
        "money" to Icons.Rounded.AttachMoney,
        "bank" to Icons.Rounded.AccountBalance,
        "card" to Icons.Rounded.CreditCard,
        "wallet" to Icons.Rounded.AccountBalanceWallet,
        "savings" to Icons.Rounded.Savings,
        "dots" to Icons.Rounded.Category,
    )

    val Transfer: ImageVector = Icons.Rounded.SwapHoriz

    fun category(key: String?): ImageVector = categories[key] ?: Icons.Rounded.Category
}
