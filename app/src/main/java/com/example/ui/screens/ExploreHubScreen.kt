package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.challenges.PersonalChallengesState
import com.example.data.finance.SubscriptionsState
import com.example.data.languages.DailyLanguagesState
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookWorkspaceState
import com.example.data.social.FriendCircleState
import com.example.ui.components.DayleafPageHeader
import com.example.ui.components.DayleafSectionHeader

@Composable
fun ExploreHubScreen(
    todayKey: String,
    currencySymbol: String,
    languagesState: DailyLanguagesState,
    nutritionState: NutritionJournalState,
    challengesState: PersonalChallengesState,
    scrapbookState: ScrapbookWorkspaceState,
    subscriptionsState: SubscriptionsState,
    friendCircleState: FriendCircleState,
    lifeListsCount: Int,
    onOpenSearch: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenScrapbook: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenFriendCircle: () -> Unit,
    onOpenLifeSpaces: () -> Unit,
    onOpenLifeLists: () -> Unit
) {
    val todayMeals = nutritionState.logsForDate(todayKey).size
    val activeChallenges = challengesState.activeChallenges().size
    val langStreak = languagesState.currentStreakDays(todayKey)
    val activeSubs = subscriptionsState.activeSubscriptions().size
    val monthlyFix = subscriptionsState.monthlyRecurringTotal()
    val friendsCount = friendCircleState.friends.size

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DayleafPageHeader(
                eyebrow = "EXPLORE",
                title = "Your spaces",
                subtitle = "Small tools for the things that make up your life.",
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("explore_search_button")) {
                            Icon(Icons.Default.Search, contentDescription = "Search Dayleaf")
                        }
                    }
                }
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)) {
                        Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.padding(11.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Make room for what matters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Explore your creative, practical and personal spaces.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { SectionEyebrow("LEARN & CARE") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExploreModuleCard(
                    title = "Daily Languages",
                    subtitle = "Short lessons, flashcards and pronunciation",
                    badge = if (langStreak > 0) "${langStreak}d streak" else "${languagesState.enrollments.size} active",
                    icon = Icons.Default.Translate,
                    tag = "explore_languages_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLanguages
                )
                ExploreModuleCard(
                    title = "Nutrition",
                    subtitle = "Meals, recipes, macros and hydration",
                    badge = if (todayMeals > 0) "$todayMeals meals today" else nutritionState.targets.objective.label,
                    icon = Icons.Default.LocalDining,
                    tag = "explore_nutrition_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenNutrition
                )
            }
        }

        item { SectionEyebrow("MONEY & ORGANIZATION") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExploreModuleCard(
                    title = "Bills & receipts",
                    subtitle = "Subscriptions, renewals and spending",
                    badge = if (activeSubs > 0) "$activeSubs active • $currencySymbol${monthlyFix.toInt()}/mo" else "Track renewals",
                    icon = Icons.Default.ReceiptLong,
                    tag = "explore_subscriptions_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSubscriptions
                )
                ExploreModuleCard(
                    title = "Life Spaces",
                    subtitle = "Focus, time capsules, people and trips",
                    badge = "5 tools",
                    icon = Icons.Default.Explore,
                    tag = "explore_spaces_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLifeSpaces
                )
            }
        }

        item { SectionEyebrow("CREATE & CONNECT") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExploreModuleCard(
                    title = "Scrapbook",
                    subtitle = "Photo collages, paper and freeform ink",
                    badge = "${scrapbookState.pages.size} pages",
                    icon = Icons.Default.Brush,
                    tag = "explore_scrapbook_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenScrapbook
                )
                ExploreModuleCard(
                    title = "Friend Circle",
                    subtitle = "Share selected snapshots and compare",
                    badge = if (friendsCount > 0) "$friendsCount friends" else "Private sharing",
                    icon = Icons.Default.Group,
                    tag = "explore_friends_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFriendCircle
                )
            }
        }

        item { SectionEyebrow("GROW & COLLECT") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExploreModuleCard(
                    title = "Challenges",
                    subtitle = "Gentle goals, milestones and progress",
                    badge = "$activeChallenges active",
                    icon = Icons.Default.EmojiEvents,
                    tag = "explore_challenges_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenChallenges
                )
                ExploreModuleCard(
                    title = "Life Lists",
                    subtitle = "Books, courses, places and milestones",
                    badge = "$lifeListsCount saved",
                    icon = Icons.Default.Bookmarks,
                    tag = "explore_lists_card",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLifeLists
                )
            }
        }
    }
}

@Composable
private fun SectionEyebrow(label: String) {
    DayleafSectionHeader(title = label)
}

@Composable
private fun ExploreModuleCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 2.dp),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 174.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(10.dp).size(20.dp))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open $title", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(1.dp))
            Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
