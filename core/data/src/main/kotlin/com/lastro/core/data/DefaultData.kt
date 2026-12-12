package com.lastro.core.data

import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind

internal object DefaultData {
    val categories = listOf(
        Category(name = "Alimentação", kind = CategoryKind.EXPENSE, icon = "restaurant", color = 0xFFF08A6EL),
        Category(name = "Mercado", kind = CategoryKind.EXPENSE, icon = "cart", color = 0xFFE9B872L),
        Category(name = "Transporte", kind = CategoryKind.EXPENSE, icon = "car", color = 0xFF7FB7E8L),
        Category(name = "Moradia", kind = CategoryKind.EXPENSE, icon = "home", color = 0xFFB59CF0L),
        Category(name = "Contas", kind = CategoryKind.EXPENSE, icon = "bolt", color = 0xFFF2D06BL),
        Category(name = "Saúde", kind = CategoryKind.EXPENSE, icon = "health", color = 0xFFEF7D95L),
        Category(name = "Educação", kind = CategoryKind.EXPENSE, icon = "school", color = 0xFF6FCFC4L),
        Category(name = "Lazer", kind = CategoryKind.EXPENSE, icon = "movie", color = 0xFFF5A3C7L),
        Category(name = "Compras", kind = CategoryKind.EXPENSE, icon = "bag", color = 0xFFC9A27EL),
        Category(name = "Assinaturas", kind = CategoryKind.EXPENSE, icon = "subs", color = 0xFF9AA7FFL),
        Category(name = "Viagem", kind = CategoryKind.EXPENSE, icon = "flight", color = 0xFF5FC2E8L),
        Category(name = "Pets", kind = CategoryKind.EXPENSE, icon = "pets", color = 0xFFD7B98EL),
        Category(name = "Outros", kind = CategoryKind.EXPENSE, icon = "dots", color = 0xFF8E897DL),
        Category(name = "Salário", kind = CategoryKind.INCOME, icon = "work", color = 0xFF8FD3A6L),
        Category(name = "Freelas", kind = CategoryKind.INCOME, icon = "payments", color = 0xFFB8E07AL),
        Category(name = "Rendimentos", kind = CategoryKind.INCOME, icon = "trending", color = 0xFF6FCFC4L),
        Category(name = "Presentes", kind = CategoryKind.INCOME, icon = "gift", color = 0xFFF5A3C7L),
        Category(name = "Outras receitas", kind = CategoryKind.INCOME, icon = "money", color = 0xFFD9F26BL),
    )
}
