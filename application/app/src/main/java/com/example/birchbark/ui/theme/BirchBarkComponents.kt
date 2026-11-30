package com.example.birchbark.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.birchbark.model.Campsite
import com.example.birchbark.util.ratingLabel
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.TextButton
import com.example.birchbark.model.CampsiteImage
import com.example.birchbark.model.ImageRepository

// See #151 in LLM.md

/**
 * Makes initials from the first letters of up to two words
 *
 * @param name the person's name.
 * @return the initials in capitals, or an empty string for a blank name.
 */
fun initialsOf(name: String): String =
    name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()

/**
 * The big gold heading at the top of a page, like "Your Lotteries" in the mockup.
 *
 * @param text the heading.
 * @param modifier modifier from the parent layout.
 */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = BirchBarkColors.Gold,
        modifier = modifier
    )
}

/**
 * A round circle with the person's initials.
 *
 * @param name the person's name, used for the initials.
 * @param modifier modifier from the parent layout.
 * @param size the diameter of the circle.
 * @param imageBytes optional raw photo bytes to display instead of initials
 */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    imageBytes: ByteArray? = null
) {
    //decode once per photo, not on every redraw
    val bitmap = remember(imageBytes) {
        imageBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Profile photo of $name",
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape).testTag("profileImage")
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .background(BirchBarkColors.AvatarGreen, CircleShape)
                .testTag("profileInitials"),
            contentAlignment = Alignment.Center
        ) {
            Text(initialsOf(name), color = BirchBarkColors.Cream)
        }
    }
}

/**
 * The strip at the top of the entrant screens: avatar, "Welcome" and the name,
 * and an optional notifications button on the right.
 *
 * @param name the entrant's name.
 * @param modifier modifier from the parent layout.
 * @param onNotificationsClick called when the bell is tapped, or null to hide the bell
 *   (until the notifications screen exists).
 * @param imageBytes optional raw photo bytes passed to [Avatar].
 * @param hasUnreadNotifications when true, displays a dot badge on the notifications bell.
 * @param onProfileClick opens the current user's profile when the avatar or welcome name is tapped.
 */
@Composable
fun UserHeader(
    name: String,
    modifier: Modifier = Modifier,
    onNotificationsClick: (() -> Unit)? = null,
    imageBytes: ByteArray? = null,
    hasUnreadNotifications: Boolean = false,
    onProfileClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
       // group the avatar and welcome text into one profile action
        Row(
            modifier = Modifier.weight(1f).then(
                if (onProfileClick != null) {
                    Modifier.clickable(onClickLabel = "Open my profile", onClick = onProfileClick)
                } else Modifier
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(name, imageBytes = imageBytes)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text("Welcome", color = BirchBarkColors.MutedText)
                Text(name, color = BirchBarkColors.Cream)
            }
        }
        if (onNotificationsClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(BirchBarkColors.TealCard)
                    .clickable(onClick = onNotificationsClick)
                    .testTag("notificationsButton")
            ) {
                Text("࿄", color = BirchBarkColors.Cream)
                if (hasUnreadNotifications) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = (-7).dp, y = 7.dp)
                            .border(1.5.dp, BirchBarkColors.TealCard, CircleShape)
                            .clip(CircleShape)
                            .background(BirchBarkColors.Gold)
                            .testTag("unreadNotificationsDot")
                    )
                }
            }
        }
    }
}

/**
 * Places the shared Back action at the top right of a screen's content.
 * @param modifier applied to the clickable Back button
 **/
@Composable
fun ScreenBackButton(
    onBack: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        TextButton(onClick = onBack, enabled = enabled, modifier = modifier) {
            Text(
                text = "‹ Back",
                color = if (enabled) BirchBarkColors.Gold
                else BirchBarkColors.Gold.copy(alpha = 0.38f)
            )
        }
    }
}

// See #136 in LLM.md
/**
 * A symbol used as an icon, like the bottom bar tabs. Sized in sp so it grows with the
 * phone's font size setting instead of staying tiny on big or high-density screens.
 *
 * @param glyph the symbol to show.
 * @param color the colour, or unspecified to take it from the parent (like a nav item).
 * @param modifier modifier from the parent layout.
 */
@Composable
fun GlyphIcon(glyph: String, color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    Text(glyph, color = color, fontSize = 24.sp, lineHeight = 28.sp, modifier = modifier)
}

/** The colours a [StatusChip] can have. */
enum class ChipKind { NEUTRAL, ACTIVE, PAST, CANCELLED }

/**
 * A small rounded label, like the rating or the status marker on a card in the mockup.
 *
 * @param text what the chip says.
 * @param kind which colours to use.
 * @param modifier modifier from the parent layout.
 */
@Composable
fun StatusChip(text: String, kind: ChipKind = ChipKind.NEUTRAL, modifier: Modifier = Modifier) {
    val background = when (kind) {
        ChipKind.NEUTRAL -> BirchBarkColors.Scrim
        ChipKind.ACTIVE -> BirchBarkColors.Teal
        ChipKind.PAST -> BirchBarkColors.AvatarGreen
        ChipKind.CANCELLED -> Color(0xFFB85C5C)
    }
    Text(
        text = text,
        color = BirchBarkColors.Cream,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/**
 * The campsite photo placeholder: the dark green gradient from the mockup.
 *
 * @param modifier modifier from the parent layout, set the size here.
 */
@Composable
fun PhotoPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(BirchBarkColors.PhotoTop, BirchBarkColors.PhotoMid, BirchBarkColors.PhotoBottom)
            )
        )
    )
}

// See #152 on LLM.md
/**
 * A big rounded card with a photo behind it, chips along the top and text along
 * the bottom. Used for campsites and reservations, like the cards in the mockup.
 *
 * @param modifier modifier from the parent layout (tests can add a testTag here).
 * @param onClick called when the card is tapped, or null if it isn't tappable.
 * @param height how tall the card is.
 * @param topRow chips shown in the top left corner.
 * @param bottomStart the text shown along the bottom, on a dark strip.
 * @param bottomEnd something shown at the bottom right, like a status marker or button.
 * @param imageUrl
 * @param campsiteId
 * @param topEnd
 * @param coverImageId selected gallery photo for this campsite card.
 */
@Composable
fun PhotoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    coverImageId: String? = null,
    height: Dp = 190.dp,
    imageUrl: String? = null,
    campsiteId: String? = null,
    topRow: @Composable RowScope.() -> Unit = {},
    topEnd: @Composable RowScope.() -> Unit = {},
    bottomStart: @Composable ColumnScope.() -> Unit,
    bottomEnd: @Composable () -> Unit = {}
) {
    // Updated to allow passing the ID throught the already existing calls. This allows us to
    // set the coverimage as owners, and create fallbacks.
    var fetchedImageData by remember(campsiteId, coverImageId, imageUrl) {
        mutableStateOf<String?>(null)
    }
    val fallbackUrl = imageUrl?.takeIf { it.isNotBlank() }

    LaunchedEffect(campsiteId, coverImageId, imageUrl) {
        if (!campsiteId.isNullOrBlank() && (coverImageId != null || fallbackUrl == null)) {
            ImageRepository().getImagesForCampsite(campsiteId, object : ImageRepository.ListCallback {
                override fun onLoaded(images: List<CampsiteImage>) {
                    fetchedImageData = ImageRepository.selectedCover(images, coverImageId)
                        ?: fallbackUrl
                                ?: images.firstOrNull { it.data.isNotBlank() }?.data
                }

                override fun onError(error: Exception) {}
            })
        }
    }

    val resolvedImage = fetchedImageData ?: fallbackUrl

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        RemotePhoto(
            imageUrl = resolvedImage,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = topRow
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = topEnd
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(BirchBarkColors.Scrim)
                .padding(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f), content = bottomStart)
            bottomEnd()
        }
    }
}

/**
 * The campsite card for lists: rating on top, then name, location and capacity.
 *
 * @param campsite the campsite to show.
 * @param onClick called when the card is tapped.
 * @param modifier modifier from the parent layout (tests can add a testTag here).
 * @param bottomEnd something shown at the bottom right, like a status marker.
 *
 */
@Composable
fun CampsiteCard(
    campsite: Campsite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bottomEnd: @Composable () -> Unit = {},
    hasUnreadNotifications: Boolean = false,
    onProfileClick: (() -> Unit)? = null
) {
    PhotoCard(
        modifier = modifier,
        onClick = onClick,
        coverImageId = campsite.coverImageId,
        imageUrl = campsite.allImages().firstOrNull(),
        campsiteId = campsite.id,
        topRow = { StatusChip(campsite.ratingLabel()) },
        bottomStart = {
            Text(
                campsite.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = BirchBarkColors.Cream
            )
            Text(campsite.location, color = BirchBarkColors.Cream)
            Text(
                if (campsite.maxOccupancy == 1) "Up to 1 guest" else "Up to ${campsite.maxOccupancy} guests",
                color = BirchBarkColors.MutedText
            )
        },
        bottomEnd = bottomEnd
    )
}

/**
 * One tappable row in a menu, like "Your Profile" in the mockup's profile page.
 *
 * @param label the row's text.
 * @param modifier modifier from the parent layout.
 * @param onClick called when the row is tapped.
 */
@Composable
fun MenuRow(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BirchBarkColors.TealCard)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = BirchBarkColors.Cream, modifier = Modifier.weight(1f))
        Text("›", color = BirchBarkColors.MutedText)
    }
}

/**
 * The big centred message for an empty page, like "Site not found" in the mockup.
 *
 * @param title the big bold text.
 * @param hint a smaller line underneath.
 * @param modifier modifier from the parent layout (tests can add a testTag here).
 */
@Composable
fun EmptyState(title: String, hint: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = BirchBarkColors.Cream,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(hint, color = BirchBarkColors.MutedText, textAlign = TextAlign.Center)
    }
}

// See #153 in LLM.md
/**
 * Loads and displays an image from either a Base64-encoded string or a remote URL.
 *
 * Decoding and network fetching run asynchronously on [Dispatchers.IO] whenever
 * [imageUrl] changes. Falls back to [PhotoPlaceholder] while loading, if [imageUrl]
 * is null or blank, or if decoding fails.
 *
 * @param imageUrl the Base64 image data or HTTP(S) URL to display, or null if none is set.
 * @param contentDescription accessibility description for the loaded image.
 * @param modifier modifier applied to the image or fallback placeholder.
 */
@Composable
fun RemotePhoto(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(imageUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(imageUrl) {
        bitmap = if (imageUrl.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                com.example.birchbark.util.ImageUtils.base64ToImageBitmap(imageUrl)
                    ?: runCatching {
                        URL(imageUrl).openStream().use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
            }
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        PhotoPlaceholder(modifier = modifier)
    }
}
