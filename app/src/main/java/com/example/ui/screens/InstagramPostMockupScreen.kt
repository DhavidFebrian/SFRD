package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.EditFotoTask

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstagramPostMockupScreen(
    task: EditFotoTask,
    listingImagesMap: Map<String, String>,
    listingImagesGalleryMap: Map<String, List<String>>,
    listingDescMap: Map<String, String>,
    listingPriceMap: Map<String, String>,
    listingTitleMap: Map<String, String> = emptyMap(),
    allMeetingListings: List<com.example.network.MeetingListing> = emptyList(),
    viewModel: com.example.ui.ScheduleViewModel? = null,
    isListingEdited: Boolean = true,
    onDismiss: () -> Unit,
    onViewDetails: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF000000) // Pure Black Instagram style
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header of screen
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            "Posts",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color(0xFF000000)
                    ),
                    modifier = Modifier.height(48.dp)
                )

                InstagramPostFeedContent(
                    task = task,
                    listingImagesMap = listingImagesMap,
                    listingImagesGalleryMap = listingImagesGalleryMap,
                    listingDescMap = listingDescMap,
                    listingPriceMap = listingPriceMap,
                    listingTitleMap = listingTitleMap,
                    allMeetingListings = allMeetingListings,
                    viewModel = viewModel,
                    isListingEdited = isListingEdited,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InstagramPostFeedContent(
    task: EditFotoTask,
    listingImagesMap: Map<String, String>,
    listingImagesGalleryMap: Map<String, List<String>>,
    listingDescMap: Map<String, String>,
    listingPriceMap: Map<String, String>,
    listingTitleMap: Map<String, String> = emptyMap(),
    allMeetingListings: List<com.example.network.MeetingListing> = emptyList(),
    viewModel: com.example.ui.ScheduleViewModel? = null,
    isSold: Boolean = false,
    isListingEdited: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val cleanId = task.idListing.trim()

    LaunchedEffect(viewModel, cleanId) {
        viewModel?.fetchListingImageIfNeeded(cleanId, task.namaMe)
        viewModel?.fetchYearlyIgPostingHistory()
    }
    val galleryList = if (cleanId.isNotBlank()) listingImagesGalleryMap[cleanId] ?: emptyList() else emptyList()
    val fallbackImg = if (cleanId.isNotBlank()) listingImagesMap[cleanId] else null
    val imagesToDisplay = remember(galleryList, fallbackImg) {
        val rawList = if (galleryList.isNotEmpty()) galleryList else listOfNotNull(fallbackImg)
        rawList.filter { img ->
            val lower = img.lowercase()
            !lower.contains("agent") &&
            !lower.contains("profile") &&
            !lower.contains("team") &&
            !lower.contains("member") &&
            !lower.contains("staff") &&
            !lower.contains("/me/") &&
            !lower.contains("avatar")
        }
    }
    
    val pagerState = rememberPagerState(initialPage = 0) { imagesToDisplay.size }
    val rawDesc = if (cleanId.isNotBlank()) listingDescMap[cleanId] ?: "" else ""
    val rawPrice = if (cleanId.isNotBlank()) listingPriceMap[cleanId] ?: "" else ""
    val scrapedTitle = if (cleanId.isNotBlank()) listingTitleMap[cleanId] ?: "" else ""
    
    // Resolve cover headline title (notes judul jika ada, otherwise NAMA DAERAH saja)
    val coverHeadlineTitle = remember(task.editNotes, task.judul, scrapedTitle, rawDesc, cleanId) {
        resolveCoverHeadlineTitle(task.editNotes, task.judul, scrapedTitle, rawDesc, cleanId)
    }
    
    // Parse dynamic details
    val details = remember(rawDesc, cleanId, rawPrice, task.judul, task.editNotes, scrapedTitle, task.namaMe) {
        parsePropertyDetails(rawDesc, cleanId, rawPrice, task.judul, scrapedTitle, editNotes = task.editNotes, namaMe = task.namaMe)
    }

    // Interaction states
    var likeCount by remember { mutableStateOf((10..150).random()) }
    var isLiked by remember { mutableStateOf(false) }
    
    var commentCount by remember { mutableStateOf((5..35).random()) }
    var isCommented by remember { mutableStateOf(false) }

    var repostCount by remember { mutableStateOf((1..15).random()) }
    var isReposted by remember { mutableStateOf(false) }

    val savedCaptionsMap = viewModel?.savedCaptionsMap?.collectAsState()?.value ?: emptyMap()
    var isSaved by remember { mutableStateOf(false) }
    var isSavingCaption by remember { mutableStateOf(false) }
    var showWaChooserDialog by remember { mutableStateOf(false) }

    var showRwcDownloadDialog by remember { mutableStateOf(false) }
    var showListingNotEditedDialog by remember { mutableStateOf(false) }
    var showWaBlastDialog by remember { mutableStateOf(false) }
    var showChangeLogDialog by remember { mutableStateOf(false) }
    var downloadedUris by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }

    // Build the dynamic default Instagram caption/description text
    val defaultCaptionText = remember(rawDesc, cleanId, rawPrice, task.namaMe, task.judul, task.editNotes, scrapedTitle) {
        buildInstagramCaption(rawDesc, cleanId, rawPrice, task.namaMe, task.judul, scrapedTitle, editNotes = task.editNotes)
    }

    var editedCaption by remember { mutableStateOf(defaultCaptionText) }
    val captionText = editedCaption
    var lastSavedCaptionSnapshot by remember(cleanId) { mutableStateOf(defaultCaptionText) }
    var changeLogs by remember(cleanId) {
        mutableStateOf<List<com.example.util.ListingChangeLogEntry>>(emptyList())
    }

    // Track website listing description changes on IO dispatcher to keep UI thread smooth
    LaunchedEffect(cleanId, scrapedTitle, rawDesc) {
        if (cleanId.isNotBlank()) {
            val updated = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (scrapedTitle.isNotBlank() || rawDesc.isNotBlank()) {
                    com.example.util.ListingChangeLogStore.recordWebsiteSnapshotIfChanged(
                        context = context,
                        listingId = cleanId,
                        scrapedTitle = scrapedTitle,
                        rawDesc = rawDesc
                    )
                } else {
                    com.example.util.ListingChangeLogStore.getLogs(context, cleanId)
                }
            }
            changeLogs = updated
        }
    }

    // Sync saved caption from database if exists
    LaunchedEffect(cleanId, savedCaptionsMap) {
        val saved = savedCaptionsMap[cleanId]
        if (!saved.isNullOrBlank()) {
            editedCaption = saved
            lastSavedCaptionSnapshot = saved
            isSaved = true
        }
    }

    // Scrollable feed content
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
    ) {
        if (isSold) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE53935)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "SOLD",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LISTING INI SUDAH SOLD (TERJUAL)",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
                    // Feed Image Container with overlaid spec card and sliding pager (Ratio 3:4, Compact, Full Width)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f) // Standard 3:4 portrait ratio
                            .background(Color(0xFF121212))
                    ) {
                        if (imagesToDisplay.isNotEmpty()) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { pageIndex ->
                                AsyncImage(
                                    model = imagesToDisplay[pageIndex],
                                    contentDescription = "Property Listing Image ${pageIndex + 1}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            // Instagram-style Page Indicator on Top Right (e.g., "1/5")
                            if (imagesToDisplay.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${pagerState.currentPage + 1}/${imagesToDisplay.size}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            // High quality placeholder
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF222222)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Memuat Foto Listing...", color = Color.Gray)
                                }
                            }
                        }

                        // Property Spec Overlay (Visible on ALL Slides)
                        if (imagesToDisplay.isNotEmpty()) {
                            // Bottom gradient overlay to make text highly readable
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                        )
                                    )
                            )

                            // Overlaid Property spec card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                            // Location Pin + Name
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = coverHeadlineTitle.uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Icons Row: LT, LB, KT, KM
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AspectRatio, contentDescription = "LT", tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("LT ${details["lt"]}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Home, contentDescription = "LB", tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("LB ${details["lb"]}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Bed, contentDescription = "KT", tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text(details["kt"] ?: "4", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Bathtub, contentDescription = "KM", tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text(details["km"] ?: "3", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Price (yellow gold text, large)
                            Text(
                                text = details["harga"] ?: "Rp. 6,50 M",
                                color = Color(0xFFFFD700), // Gold
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // "HOT SALE" Red badge
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFE53935), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "HOT SALE",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Footer details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "PROUDLY RAY WHITE",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    "ID ${details["id"]}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        }

                        if (!isListingEdited) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.58f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = Color(0xFFD32F2F).copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.9f))
                                ) {
                                    Text(
                                        text = "LISTING BELUM EDIT",
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Slide Indicator Dots directly below image container
                    if (imagesToDisplay.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(imagesToDisplay.size) { index ->
                                val isSelected = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .size(if (isSelected) 6.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color(0xFF0095F6) else Color.White.copy(alpha = 0.3f))
                                )
                            }
                        }
                    }

                    // Sleek Interactive Post Details Container
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF161616)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Toolbar Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Like
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable {
                                            isLiked = !isLiked
                                            if (isLiked) likeCount++ else likeCount--
                                        }
                                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (isLiked) Color.Red else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$likeCount",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Comment
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable {
                                            isCommented = !isCommented
                                            if (isCommented) commentCount++ else commentCount--
                                        }
                                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Komen",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$commentCount",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Repost
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable {
                                            isReposted = !isReposted
                                            if (isReposted) repostCount++ else repostCount--
                                        }
                                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Autorenew,
                                        contentDescription = "Repost",
                                        tint = if (isReposted) Color(0xFF4CAF50) else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$repostCount",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Share
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, editedCaption)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Bagikan Caption ke WhatsApp"))
                                        }
                                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Share WA",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Save Caption to Database
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            if (!isSavingCaption) {
                                                isSavingCaption = true
                                                viewModel?.saveCaptionToDatabase(cleanId, editedCaption) { success, msg ->
                                                    isSavingCaption = false
                                                    if (success) {
                                                        isSaved = true
                                                        changeLogs = com.example.util.ListingChangeLogStore.recordCaptionChange(
                                                            context = context,
                                                            listingId = cleanId,
                                                            source = "Simpan Caption",
                                                            previousCaption = lastSavedCaptionSnapshot,
                                                            newCaption = editedCaption
                                                        )
                                                        lastSavedCaptionSnapshot = editedCaption
                                                        Toast.makeText(context, "✓ $msg", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "✗ $msg", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        }
                                        .background(
                                            if (isSaved) Color(0xFFFFDF00).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSaved) Color(0xFFFFDF00).copy(alpha = 0.4f) else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    if (isSavingCaption) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFFFFDF00)
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "Save Caption",
                                                tint = if (isSaved) Color(0xFFFFDF00) else Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (isSaved) {
                                                Text(
                                                    text = "Saved",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFFFDF00)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            // Editable Caption Section
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EditNote,
                                            contentDescription = null,
                                            tint = Color(0xFFFFDF00),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Pratinjau Caption Posting (Bisa Di-edit):",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFFFDF00),
                                            letterSpacing = 0.5.sp
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        // Reset button
                                        if (editedCaption != defaultCaptionText) {
                                            TextButton(
                                                onClick = {
                                                    val previous = editedCaption
                                                    editedCaption = defaultCaptionText
                                                    changeLogs = com.example.util.ListingChangeLogStore.recordCaptionChange(
                                                        context = context,
                                                        listingId = cleanId,
                                                        source = "Reset Caption",
                                                        previousCaption = previous,
                                                        newCaption = defaultCaptionText
                                                    )
                                                    lastSavedCaptionSnapshot = defaultCaptionText
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "Reset",
                                                    fontSize = 11.sp,
                                                    color = Color.White.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        // Copy button
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(editedCaption))
                                                Toast.makeText(context, "Caption berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Salin Caption",
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = editedCaption,
                                    onValueChange = {
                                        editedCaption = it
                                        isSaved = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFF0D1117),
                                        unfocusedContainerColor = Color(0xFF0D1117),
                                        focusedBorderColor = Color(0xFFFFDF00).copy(alpha = 0.8f),
                                        unfocusedBorderColor = Color(0xFF30363D),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    placeholder = {
                                        Text(
                                            text = "Tulis caption postingan...",
                                            color = Color.Gray,
                                            fontSize = 13.sp
                                        )
                                    }
                                )
                            }

                            // ── Real Description (Asli dari Website, tanpa format ulang) ──────────
                            val realDescriptionText = remember(scrapedTitle, rawDesc) {
                                val rawBody = rawDesc
                                    .replace("(?i)<br\\s*/?>".toRegex(), "\n")
                                    .replace("(?i)</p>".toRegex(), "\n")
                                    .replace("<[^>]*>".toRegex(), "")
                                    .trim()
                                val cleanWebTitle = scrapedTitle.replace("<[^>]*>".toRegex(), "").trim()
                                buildString {
                                    if (cleanWebTitle.isNotBlank()) {
                                        append(cleanWebTitle)
                                        if (rawBody.isNotBlank()) append("\n\n")
                                    }
                                    append(rawBody)
                                }.ifBlank { "Deskripsi asli dari website belum tersedia." }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = Color(0xFF58A6FF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Real Description (Asli dari Website):",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF58A6FF),
                                            letterSpacing = 0.5.sp
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(realDescriptionText))
                                            Toast.makeText(context, "Real Description berhasil disalin!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Salin Real Description",
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                androidx.compose.foundation.text.selection.SelectionContainer {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF0D1117), RoundedCornerShape(12.dp))
                                            .border(1.dp, Color(0xFF30363D), RoundedCornerShape(12.dp))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = realDescriptionText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color(0xFFC9D1D9),
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                        )
                                    }
                                }
                            }

                            // ── Professional Dashboard: Monitoring Data Listing ───────────────────
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp, bottom = 8.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF161B22) // Premium dark dashboard card
                                ),
                                border = BorderStroke(1.dp, Color(0xFF30363D))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Dashboard Header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(Color(0xFF0D1117), CircleShape)
                                                    .border(1.dp, Color(0xFFFFDF00).copy(alpha = 0.5f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Analytics,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFDF00),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = "MONITORING DATA LISTING",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                    color = Color(0xFFFFDF00),
                                                    letterSpacing = 0.8.sp
                                                )
                                                Text(
                                                    text = "Professional Dashboard · ID #$cleanId",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        Surface(
                                            color = if (task.done) Color(0xFF238636) else Color(0xFF9E6A03),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (task.done) "SUDAH POST" else "BELUM POST",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontSize = 9.sp
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFF30363D))

                                    // KPI Metrics Grid
                                    val yearlyIgHistory by viewModel?.yearlyIgPostingHistory?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
                                    val editTasksState by viewModel?.allEditFotoTasks?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
                                    val weeklyIgListingsState by viewModel?.weeklyMeetingIgListings?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
                                    val allMonthlyMeetingState by viewModel?.allMonthlyMeetingListings?.collectAsState() ?: remember { mutableStateOf(emptyList()) }

                                    val igHistory = remember(cleanId, yearlyIgHistory, editTasksState, weeklyIgListingsState, allMonthlyMeetingState, allMeetingListings) {
                                        viewModel?.getIgPostingHistory(cleanId)
                                    }

                                    val historyListings = remember(allMeetingListings, cleanId) {
                                        allMeetingListings.filter { it.idListing.trim() == cleanId }
                                    }
                                    val postedCount = remember(igHistory, historyListings, task.done, task.postingIg) {
                                        if (igHistory != null && igHistory.count > 0) {
                                            igHistory.count
                                        } else {
                                            val count = historyListings.count { it.postingIg.trim().lowercase() in listOf("done", "ya", "yes", "true", "✔", "1") }
                                            if (count == 0 && (task.done || task.postingIg)) 1 else count
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // KPI 1: Histori Posting IG
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF21262D), RoundedCornerShape(10.dp))
                                                .border(1.dp, Color(0xFF30363D), RoundedCornerShape(10.dp))
                                                .padding(10.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "TOTAL POSTING IG",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "$postedCount Kali",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                    color = Color(0xFF58A6FF)
                                                )
                                            }
                                        }

                                        // KPI 2: Marketing (ME)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF21262D), RoundedCornerShape(10.dp))
                                                .border(1.dp, Color(0xFF30363D), RoundedCornerShape(10.dp))
                                                .padding(10.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "MARKETING (ME)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = task.namaMe.uppercase().ifBlank { "N/A" },
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // KPI 3: Jadwal Posting Current
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF21262D), RoundedCornerShape(10.dp))
                                                .border(1.dp, Color(0xFF30363D), RoundedCornerShape(10.dp))
                                                .padding(10.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "JADWAL POSTING",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = task.jadwalPosting.ifBlank { "Belum Terjadwal" },
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF7EE787),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        // KPI 4: Estimasi Area
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF21262D), RoundedCornerShape(10.dp))
                                                .border(1.dp, Color(0xFF30363D), RoundedCornerShape(10.dp))
                                                .padding(10.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "ESTIMASI AREA",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = details["lokasi"]?.uppercase() ?: "JAKARTA SELATAN",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFFFFA657),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Status & Riwayat Posting IG (Persis seperti IgPostingInfoCard di Tambah Data Meeting)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = if (igHistory?.isPosted == true) Color(0xFF0D2137) else Color(0xFF161B22),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (igHistory?.isPosted == true) Color(0xFF1F6FEB).copy(alpha = 0.6f) else Color(0xFF30363D)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (igHistory?.isPosted == true) Icons.Default.CheckCircle else Icons.Default.Info,
                                                contentDescription = null,
                                                tint = if (igHistory?.isPosted == true) Color(0xFF58A6FF) else Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (igHistory?.isPosted == true) "Terdeteksi Post IG 2026" else "Belum Pernah Post IG 2026",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (igHistory?.isPosted == true) Color(0xFF79C0FF) else Color.White.copy(alpha = 0.85f)
                                                )
                                                
                                                if (igHistory?.isPosted == true) {
                                                    Text(
                                                        text = "Diposting sebanyak ${igHistory.count} kali.",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color.White.copy(alpha = 0.75f)
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Tanggal Post:",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFF58A6FF)
                                                    )
                                                    igHistory.dates.forEach { date ->
                                                        Text(
                                                            text = "• $date",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                            color = Color.White.copy(alpha = 0.9f),
                                                            modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = "Belum ada riwayat postingan di Instagram untuk tahun ini.",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.5f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Informasi Task & Konten
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Color(0xFF161B22),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF30363D))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Assignment,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFA657),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "INFORMASI TASK & KONTEN",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = Color(0xFFFFA657)
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF21262D))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("ID Listing", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                Text("#${cleanId.ifBlank { "N/A" }}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF58A6FF))
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Judul / Lokasi Task", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                Text(
                                                    text = task.judul.ifBlank { details["lokasi"] ?: "N/A" },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Marketing (ME)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                Text(task.namaMe.ifBlank { "N/A" }, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Status Edit", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                Text(
                                                    text = if (task.done) "Selesai (Done)" else "Dalam Proses (Pending)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (task.done) Color(0xFF7EE787) else Color(0xFFFFA657)
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Status Posting IG", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                Text(
                                                    text = if (task.postingIg) "Sudah Diposting" else "Belum Diposting",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (task.postingIg) Color(0xFF7EE787) else Color(0xFFFF7B72)
                                                )
                                            }

                                            if (task.jadwalPosting.isNotBlank() && task.jadwalPosting != "-") {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Jadwal Posting", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                    Text(task.jadwalPosting, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF7EE787))
                                                }
                                            }

                                            if (task.source.isNotBlank()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Sumber / Sheet", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                                    Text(task.source, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.8f))
                                                }
                                            }

                                            if (task.editNotes.isNotBlank()) {
                                                Column(modifier = Modifier.padding(top = 2.dp)) {
                                                    Text("Catatan (Notes):", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFF0883E))
                                                    Text(
                                                        text = task.editNotes,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.9f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Detail Metadata Spreadsheet Lainnya
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF0D1117), RoundedCornerShape(8.dp))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Harga Properti", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                            Text(details["harga"] ?: "N/A", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFFD700))
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Judul Terpilih (Posts)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                                            Text(
                                                text = details["title"] ?: "N/A",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Listing Change Log button (between Informasi Task & Konten and Action buttons)
                    OutlinedButton(
                        onClick = {
                            changeLogs = com.example.util.ListingChangeLogStore.getLogs(context, cleanId)
                            showChangeLogDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFDF00).copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF161B22),
                            contentColor = Color(0xFFFFDF00)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = Color(0xFFFFDF00),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Listing Change Log",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFDF00)
                        )
                        if (changeLogs.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFFFDF00).copy(alpha = 0.2f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${changeLogs.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFFDF00),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action buttons row (Copy text, Download Foto, Detail Listing)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Copy Description button
                        Button(
                            onClick = {
                                val copyableText = captionText.removePrefix("raywhitecipete ").trim()
                                clipboardManager.setText(AnnotatedString(copyableText))
                                Toast.makeText(context, "Deskripsi berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF262626) // Soft IG gray-black button
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salin Teks", color = Color.White, fontSize = 11.sp)
                        }

                        // 2. Download Foto button (Middle button for RWC portal Design 3 cover & images)
                        Button(
                            onClick = {
                                if (!isListingEdited) {
                                    showListingNotEditedDialog = true
                                } else if (cleanId.isNotBlank()) {
                                    showRwcDownloadDialog = true
                                } else {
                                    Toast.makeText(context, "ID Listing tidak tersedia", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1.1f),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListingEdited) Color(0xFF25D366) else Color(0xFFD32F2F)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                if (isListingEdited) Icons.Default.Download else Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (isListingEdited) "Download Foto" else "Belum Edit",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 3. Detail Listing button
                        Button(
                            onClick = {
                                if (cleanId.isNotBlank()) {
                                    try {
                                        val url = "https://raywhitecipete.net/ListingView/Detail/$cleanId"
                                        val webIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                        context.startActivity(webIntent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Gagal membuka web: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "ID Listing tidak tersedia", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF262626)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Detail Listing", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Blast to WA Group Big Button
                    Button(
                        onClick = {
                            try {
                                // 1. Copy description to clipboard first as the definitive content to be posted
                                clipboardManager.setText(AnnotatedString(captionText))
                                Toast.makeText(
                                    context, 
                                    "Deskripsi disalin! Membuka WhatsApp, pilih grup Anda untuk menempelkan pesan secara otomatis.", 
                                    Toast.LENGTH_LONG
                                ).show()

                                // 2. Launch WhatsApp with pre-filled text parameter via whatsapp://send
                                val encodedText = android.net.Uri.encode(captionText)
                                val uri = android.net.Uri.parse("whatsapp://send?text=$encodedText")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                try {
                                    val encodedText = android.net.Uri.encode(captionText)
                                    val uri = android.net.Uri.parse("https://api.whatsapp.com/send?text=$encodedText")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    context.startActivity(intent)
                                } catch (ex: Exception) {
                                    try {
                                        val encodedText = android.net.Uri.encode(captionText)
                                        val uri = android.net.Uri.parse("https://wa.me/?text=$encodedText")
                                        val intent = Intent(Intent.ACTION_VIEW, uri)
                                        context.startActivity(intent)
                                    } catch (ex2: Exception) {
                                        Toast.makeText(context, "Gagal membuka WhatsApp: ${ex2.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366) // WA Green call-to-action button
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "WhatsApp Icon",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Blast ke WA Group",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }

    if (showRwcDownloadDialog) {
        val initialHeadline = remember(task.judul, task.editNotes, scrapedTitle, rawDesc, cleanId) {
            resolveCoverHeadlineTitle(task.editNotes, task.judul, scrapedTitle, rawDesc, cleanId)
        }
        RwcDesign3DownloadDialog(
            listingId = cleanId,
            initialCoverTitle = initialHeadline,
            onDismiss = { showRwcDownloadDialog = false },
            onDownloadSuccess = { uris, title ->
                showRwcDownloadDialog = false
                downloadedUris = uris
                showWaBlastDialog = true
            }
        )
    }

    if (showListingNotEditedDialog) {
        AlertDialog(
            onDismissRequest = { showListingNotEditedDialog = false },
            icon = {
                Icon(
                    Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    "Listing Belum Edit",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Foto belum dapat di-download sebelum listing selesai diedit.",
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = .55f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Please contact Production Team",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        "Pesan WhatsApp akan menyertakan link detail listing #${cleanId.ifBlank { "N/A" }}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cleanId.isBlank()) {
                            Toast.makeText(context, "ID Listing tidak tersedia", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val detailUrl = "https://raywhitecipete.net/ListingView/Detail/$cleanId"
                        val message = detailUrl
                        val waUrl = "https://wa.me/6285169671344?text=${android.net.Uri.encode(message)}"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(waUrl)))
                            showListingNotEditedDialog = false
                        }.onFailure {
                            Toast.makeText(context, "Gagal membuka WhatsApp", Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chat Production")
                }
            },
            dismissButton = {
                TextButton(onClick = { showListingNotEditedDialog = false }) {
                    Text("Nanti")
                }
            }
        )
    }

    if (showWaBlastDialog) {
        WaBlastPostDialog(
            initialCaption = captionText,
            downloadedUris = downloadedUris,
            listingId = cleanId,
            onDismiss = { showWaBlastDialog = false }
        )
    }

    if (showChangeLogDialog) {
        AlertDialog(
            onDismissRequest = { showChangeLogDialog = false },
            containerColor = Color(0xFF161B22),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFC9D1D9),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color(0xFFFFDF00),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Listing Change Log #${cleanId.ifBlank { "-" }}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${changeLogs.size} riwayat perubahan deskripsi",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8B949E)
                        )
                    }
                }
            },
            text = {
                if (changeLogs.isEmpty()) {
                    Text(
                        text = "Belum ada riwayat perubahan deskripsi yang tercatat untuk listing ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8B949E)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        changeLogs.forEach { entry ->
                            val badgeColor = when (entry.source) {
                                "Website Listing" -> Color(0xFF58A6FF)
                                "Simpan Caption" -> Color(0xFF3FB950)
                                else -> Color(0xFFFFDF00)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0D1117), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFF30363D), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = entry.source,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Text(
                                    text = entry.formattedDateTime(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFFFDF00),
                                    fontSize = 11.sp
                                )

                                Text(
                                    text = entry.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    fontSize = 12.sp
                                )

                                if (entry.removedLines.isNotEmpty()) {
                                    entry.removedLines.take(6).forEach { removed ->
                                        Text(
                                            text = "- $removed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFF7B72),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }

                                if (entry.addedLines.isNotEmpty()) {
                                    entry.addedLines.take(6).forEach { added ->
                                        Text(
                                            text = "+ $added",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF56D364),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangeLogDialog = false }) {
                    Text("Tutup", color = Color(0xFFFFDF00), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// Parser helper function to extract specs from Ray White description dynamically
private fun parsePropertyDetails(rawDesc: String, idListing: String, rawPrice: String, title: String, scrapedTitle: String = "", editNotes: String = "", namaMe: String = ""): Map<String, String> {
    val details = mutableMapOf<String, String>()
    
    // Strip HTML tags
    val cleanDesc = rawDesc.replace("<[^>]*>".toRegex(), "")
    val descLower = cleanDesc.lowercase()

    // 1. ID
    details["id"] = idListing.ifBlank { "8255" }

    // 10. Lokasi (Location) - computed first for title fallback
    val lokasiVal = extractPropertyLocation(descLower, title.lowercase(), scrapedTitle.lowercase(), idListing = idListing)
    details["lokasi"] = lokasiVal

    // 2. Title - Use task.judul or notes if available, otherwise capitalize first line of description or fallback
    val displayTitle = selectPropertyTitle(scrapedTitle, title, cleanDesc, lokasiVal, editNotes = editNotes, namaMe = namaMe)
    details["title"] = displayTitle.uppercase()

    // 3. Price
    val displayPrice = if (rawPrice.isNotBlank() && !rawPrice.contains("Hubungi", ignoreCase = true)) {
        rawPrice
    } else {
        // Try parsing price from description if not available
        // e.g., "6,5 M" or "6.5M" or "Rp 6.500.000.000" or similar
        val priceRegex = Regex("(?:harga|rp|idr)[:\\s-]*([\\d\\.,]+(?:\\s*(?:milyar|miliar|juta|m|jt|b|t))?)")
        val match = priceRegex.find(descLower)
        if (match != null) {
            val pVal = match.groupValues[1].uppercase().trim()
            if (pVal.endsWith("M") || pVal.contains("MILYAR") || pVal.contains("MILIAR")) {
                "Rp. ${pVal.replace("MILYAR", "M").replace("MILIAR", "M").trim()}"
            } else if (pVal.endsWith("JT") || pVal.contains("JUTA")) {
                "Rp. ${pVal.replace("JUTA", "Jt").trim()}"
            } else {
                "Rp. $pVal"
            }
        } else {
            "Rp. Hubungi Agent"
        }
    }
    details["harga"] = displayPrice
        .replace("(?i)\\bper\\s*meter\\b".toRegex(), "/ m2")
        .replace("(?i)\\bper\\s*m2\\b".toRegex(), "/ m2")
        .replace("(?i)\\bper\\s*m²\\b".toRegex(), "/ m2")
        .replace("(?i)/\\s*meter\\b".toRegex(), "/ m2")

    // Support combined LT/LB parsing (e.g. LT/LB 936/600 or LT/LB 936 / 600 or LT/LB : 936/600)
    val combinedLtLbRegex = Regex("(?i)\\b(?:lt\\s*/\\s*lb|luas\\s*tanah\\s*/\\s*luas\\s*bangunan|lt\\s*-\\s*lb)\\s*[:\\s-]*(\\d+)\\s*[\\s/-]+\\s*(\\d+)")
    val combinedLbLtRegex = Regex("(?i)\\b(?:lb\\s*/\\s*lt|luas\\s*bangunan\\s*/\\s*luas\\s*tanah|lb\\s*-\\s*lt)\\s*[:\\s-]*(\\d+)\\s*[\\s/-]+\\s*(\\d+)")
    
    val combinedLtLbMatch = combinedLtLbRegex.find(descLower)
    val combinedLbLtMatch = combinedLbLtRegex.find(descLower)
    
    var parsedLt: String? = null
    var parsedLb: String? = null
    
    if (combinedLtLbMatch != null) {
        parsedLt = combinedLtLbMatch.groupValues[1]
        parsedLb = combinedLtLbMatch.groupValues[2]
    } else if (combinedLbLtMatch != null) {
        parsedLb = combinedLbLtMatch.groupValues[1]
        parsedLt = combinedLbLtMatch.groupValues[2]
    }

    // 4. LT (Luas Tanah)
    if (parsedLt != null) {
        details["lt"] = parsedLt
    } else {
        val ltRegex = Regex("(?:lt|luas\\s*tanah)[:\\s\\.]*(\\d+)")
        val ltMatch = ltRegex.find(descLower)
        details["lt"] = ltMatch?.groupValues?.get(1) ?: "323" // Fallback
    }

    // 5. LB (Luas Bangunan)
    if (parsedLb != null) {
        details["lb"] = parsedLb
    } else {
        val lbRegex = Regex("(?:lb|luas\\s*bangunan)[:\\s\\.]*(\\d+)")
        val lbMatch = lbRegex.find(descLower)
        details["lb"] = lbMatch?.groupValues?.get(1) ?: "300" // Fallback
    }

    // 6. KT (Kamar Tidur)
    val ktRegex = Regex("(?:kt|kamar\\s*tidur|k\\.?\\s*tidur)[:\\s\\.]*(\\d+(?:\\s*\\+\\s*\\d+)?)")
    val ktMatch = ktRegex.find(descLower)
    details["kt"] = ktMatch?.groupValues?.get(1) ?: "4+1"

    // 7. KM (Kamar Mandi)
    val kmRegex = Regex("(?:km|kamar\\s*mandi|k\\.?\\s*mandi)[:\\s\\.]*(\\d+(?:\\s*\\+\\s*\\d+)?)")
    val kmMatch = kmRegex.find(descLower)
    details["km"] = kmMatch?.groupValues?.get(1) ?: "3+1"

    // 8. Garasi
    val garasiRegex = Regex("(?:garasi)[:\\s\\.]*(\\d+)")
    val garasiMatch = garasiRegex.find(descLower)
    details["garasi"] = if (garasiMatch != null) "${garasiMatch.groupValues[1]} Mobil" else "1 Mobil"

    // 9. Carport
    val carportRegex = Regex("(?:carport)[:\\s\\.]*(\\d+)")
    val carportMatch = carportRegex.find(descLower)
    details["carport"] = if (carportMatch != null) "${carportMatch.groupValues[1]} Mobil" else "2 Mobil"

    // 11. Additional features (e.g. Swimming Pool, Garden, Security, etc.)
    details["swimming_pool"] = if (descLower.contains("kolam renang") || descLower.contains("swimming pool") || descLower.contains("pool")) "Bisa Untuk Swimming Pool" else "Halaman Belakang Luas"
    details["security"] = if (descLower.contains("security") || descLower.contains("satpam") || descLower.contains("one gate")) "One Gate System, 24-Hour Security" else "Lingkungan Aman & Tenang"
    details["sertifikat"] = if (descLower.contains("shm") || descLower.contains("sertifikat hak milik")) "SHM & IMB Lengkap" else "Sertifikat Hak Milik (SHM)"

    return details
}

// Check if a line is just numbers or stats (e.g. "6 5 2" or "6/5/2" or starts with numbers without letters)
private fun isLineJustNumbersOrStats(line: String): Boolean {
    val trimmed = line.trim()
    val cleaned = trimmed.replace("[•\\-\\+\\*\\s\\t/\\|\\.,]".toRegex(), "")
    if (cleaned.all { it.isDigit() } && cleaned.isNotEmpty()) {
        return true
    }
    val digitsCount = trimmed.count { it.isDigit() }
    val lettersCount = trimmed.count { it.isLetter() }
    if (lettersCount == 0 && digitsCount > 0) {
        return true
    }
    if (trimmed.matches("^\\s*\\d+\\s+\\d+\\s+\\d+\\s*$".toRegex()) ||
        trimmed.matches("^\\s*\\d+([\\s/\\|\\+\\-]+)\\d+([\\s/\\|\\+\\-]+)\\d+\\s*$".toRegex())) {
        return true
    }
    return false
}

// Helper function to resolve Cover / Headline 1 Title
// Rules:
// 1. If notes contains "judul XYZ", return notes title.
// 2. If NO notes title -> DO NOT use full web title! Extract location name only (e.g. "GADING SERPONG", "CIPETE", etc.).
fun resolveCoverHeadlineTitle(
    notes: String,
    taskTitle: String,
    scrapedTitle: String,
    desc: String = "",
    idListing: String = ""
): String {
    val notesJudul = com.example.ui.extractJudulFromNotes(notes)
        ?: com.example.ui.extractJudulFromNotes(taskTitle)
    if (!notesJudul.isNullOrBlank()) {
        return notesJudul.trim()
    }

    val locationName = extractPropertyLocation(
        descLower = desc.lowercase(),
        titleLower = taskTitle.lowercase(),
        scrapedTitleLower = scrapedTitle.lowercase(),
        idListing = idListing
    )

    if (locationName.isNotBlank() && locationName.uppercase() != "INDONESIA") {
        return locationName.uppercase()
    }

    return "JAKARTA SELATAN"
}

// Select a valid property title, preferring rich headlines written in Deskripsi Lengkap over generic web titles
private fun selectPropertyTitle(
    scrapedTitle: String,
    judulTask: String,
    cleanDesc: String,
    lokasi: String,
    editNotes: String = "",
    namaMe: String = ""
): String {
    val cleanJudulTask = judulTask.replace("<[^>]*>".toRegex(), "").trim()
    val cleanScraped = scrapedTitle.replace("<[^>]*>".toRegex(), "").trim()

    fun isValidTitle(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase().trim()
        if (isLineJustNumbersOrStats(text) || isStatusTagText(text)) return false
        if (lower == "for sale" || lower == "for rent" || lower == "for sale / rent" ||
            lower == "[for sale]" || lower == "[for rent]" || lower == "[for sale / rent]" ||
            lower.startsWith("properti #")
        ) return false
        return true
    }

    // SPECIAL EXCEPTION FOR MARKETING "ILHAM":
    // Ilham selalu membuat judul khusus (bisa multi-baris) di bagian atas Deskripsi Lengkap di web.
    // Prioritaskan judul dari Deskripsi Lengkap di atas judul spreadsheet/notes agar selalu akurat.
    val isIlham = namaMe.contains("ilham", ignoreCase = true) ||
        Regex("\\bilham\\b", RegexOption.IGNORE_CASE).containsMatchIn(cleanDesc)
    if (isIlham && cleanDesc.isNotBlank()) {
        val dlIdx = cleanDesc.indexOf("Deskripsi Lengkap:", ignoreCase = true)
        val dlAltIdx = if (dlIdx == -1) cleanDesc.indexOf("Deskripsi Lengkap", ignoreCase = true) else dlIdx
        if (dlAltIdx != -1) {
            val headerLen = if (dlIdx != -1) "Deskripsi Lengkap:".length else "Deskripsi Lengkap".length
            val dlBody = cleanDesc.substring(dlAltIdx + headerLen)
            val lines = dlBody.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            val headlineLines = mutableListOf<String>()
            for (line in lines) {
                val lower = line.lowercase()
                val isSpecKey = lower.startsWith("luas tanah") || Regex("^lt\\b").containsMatchIn(lower) ||
                        Regex("^luas\\s*[:\\d]").containsMatchIn(lower) ||
                        lower.startsWith("luas bangunan") || Regex("^lb\\b").containsMatchIn(lower) ||
                        lower.startsWith("kamar tidur") || Regex("^kt\\b").containsMatchIn(lower) ||
                        lower.startsWith("kamar mandi") || Regex("^km\\b").containsMatchIn(lower) ||
                        lower.startsWith("sertifikat") || lower.startsWith("shm") ||
                        lower.startsWith("garasi") || lower.startsWith("carport") ||
                        lower.startsWith("dimensi") || lower.startsWith("menghadap") ||
                        Regex("^hadap\\b").containsMatchIn(lower) ||
                        lower.startsWith("harga") || lower.startsWith("listing id") ||
                        lower.startsWith("dengan spek") || lower.startsWith("dengan spesifikasi") ||
                        lower.contains("ray white") || lower.contains("hubungi kami") || lower.contains("contact us")

                if (isSpecKey) {
                    if (headlineLines.isNotEmpty()) break
                    continue
                }
                if (isValidTitle(line) && line.length >= 3) {
                    headlineLines.add(line)
                    if (headlineLines.size >= 4) break
                }
            }
            if (headlineLines.isNotEmpty()) {
                return headlineLines.joinToString("\n")
            }
        }
    }

    // 1. PRIORITY 1: Scraped web title (judul asli listing dari website — bukan judul spreadsheet!)
    // Judul spreadsheet hanya digunakan untuk cover template & auto-fill kolom Judul saat download.
    if (isValidTitle(cleanScraped)) {
        return cleanScraped
    }

    // 2. PRIORITY 2: Prefer rich title line inside Deskripsi Lengkap
    if (cleanDesc.isNotBlank()) {
        val lines = cleanDesc.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            val lower = line.lowercase()
            val isSpecKey = lower.startsWith("luas tanah") || lower.startsWith("lt") ||
                    lower.startsWith("luas bangunan") || lower.startsWith("lb") ||
                    lower.startsWith("kamar tidur") || lower.startsWith("kt") ||
                    lower.startsWith("kamar mandi") || lower.startsWith("km") ||
                    lower.startsWith("sertifikat") || lower.startsWith("shm") ||
                    lower.startsWith("garasi") || lower.startsWith("carport") ||
                    lower.startsWith("dimensi") || lower.startsWith("menghadap") ||
                    lower.startsWith("harga") || lower.startsWith("listing id") ||
                    lower.startsWith("dengan spek") || lower.startsWith("dengan spesifikasi") ||
                    lower.contains("deskripsi lengkap") || lower.contains("ray white") ||
                    lower.contains("hubungi kami") || lower.contains("contact us")

            if (!isSpecKey && isValidTitle(line) && line.length >= 5) {
                return line
            }
        }
    }

    // 3. PRIORITY 3: Fallback to notes / task title only if website has no title
    val notesTitle = com.example.ui.extractJudulFromNotes(editNotes)
        ?: com.example.ui.extractJudulFromNotes(judulTask)
    if (!notesTitle.isNullOrBlank()) {
        return notesTitle.trim()
    }
    if (isValidTitle(cleanJudulTask) && !cleanJudulTask.startsWith("Properti #")) {
        return cleanJudulTask
    }
    if (isValidTitle(cleanJudulTask)) {
        return cleanJudulTask
    }

    // 5. Default fallback
    val cleanLokasi = lokasi.lowercase().split(" ").joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
    return "Rumah 2 Lantai di Lokasi Strategis Area ${if (cleanLokasi.isNotBlank()) cleanLokasi else "Cipete"}"
}

// Beautifully format individual bullet points to keep them clean and professional
private fun formatBulletPoint(line: String): String {
    var cleanedLine = line.trim()
    while (cleanedLine.isNotEmpty() && (cleanedLine.startsWith("•") || cleanedLine.startsWith("-") || cleanedLine.startsWith("*") || cleanedLine.startsWith("+") || cleanedLine.startsWith("o") || cleanedLine.startsWith("~"))) {
        cleanedLine = cleanedLine.substring(1).trim()
    }
    cleanedLine = cleanedLine.replace("^\\d+[\\.\\)]\\s*".toRegex(), "").trim()
    
    // Remove trailing commas or semicolons
    while (cleanedLine.endsWith(",") || cleanedLine.endsWith(";")) {
        cleanedLine = cleanedLine.substring(0, cleanedLine.length - 1).trim()
    }
    
    val lower = cleanedLine.lowercase()
    
    // Check dimension pattern first (e.g. "Luas tanah 15x21", "Dimensi 8,3 x 14,3", "15 x 21 m")
    val dimRegex = Regex("(?i)(?:luas\\s*tanah\\s*|dimensi\\s*)?(\\d+(?:[.,]\\d+)?)\\s*[x×\\*]\\s*(\\d+(?:[.,]\\d+)?)")
    val dimMatch = dimRegex.find(cleanedLine)
    if (dimMatch != null && (lower.contains("x") || lower.contains("×") || lower.contains("*") || lower.contains("dimensi"))) {
        val w = dimMatch.groupValues[1]
        val h = dimMatch.groupValues[2]
        return "• Dimensi $w × $h meter"
    }

    // Check for combined LT/LB line (e.g. LT/LB 936/600)
    val combinedLtLbRegex = Regex("(?i)\\b(?:lt\\s*/\\s*lb|luas\\s*tanah\\s*/\\s*luas\\s*bangunan|lt\\s*-\\s*lb)\\s*[:\\s-]*(\\d+(?:[.,]\\d+)?)\\s*[\\s/-]+\\s*(\\d+(?:[.,]\\d+)?)")
    val combinedLbLtRegex = Regex("(?i)\\b(?:lb\\s*/\\s*lt|luas\\s*bangunan\\s*/\\s*luas\\s*tanah|lb\\s*-\\s*lt)\\s*[:\\s-]*(\\d+(?:[.,]\\d+)?)\\s*[\\s/-]+\\s*(\\d+(?:[.,]\\d+)?)")
    
    val combinedLtLbMatch = combinedLtLbRegex.find(lower)
    if (combinedLtLbMatch != null) {
        val ltVal = combinedLtLbMatch.groupValues[1]
        val lbVal = combinedLtLbMatch.groupValues[2]
        return "• Luas Tanah : $ltVal m2\n• Luas Bangunan : $lbVal m2"
    }
    
    val combinedLbLtMatch = combinedLbLtRegex.find(lower)
    if (combinedLbLtMatch != null) {
        val lbVal = combinedLbLtMatch.groupValues[1]
        val ltVal = combinedLbLtMatch.groupValues[2]
        return "• Luas Tanah : $ltVal m2\n• Luas Bangunan : $lbVal m2"
    }
    
    // 1. Luas Tanah (LT) — also handles standalone "Luas 120 m2" / "Luas : 120 m2"
    if (lower.startsWith("luas tanah") || Regex("^lt\\b").containsMatchIn(lower) || Regex("^luas\\s*[:\\d]").containsMatchIn(lower)) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine
                .replace("(?i)luas\\s*tanah".toRegex(), "")
                .replace("(?i)^luas\\b".toRegex(), "")
                .replace("(?i)\\blt\\b".toRegex(), "")
                .trim()
        }
        val cleanValue = value.replace("(?i)m2".toRegex(), "")
                             .replace("(?i)m²".toRegex(), "")
                             .replace("(?i)meter".toRegex(), "")
                             .trim()

        val numberMatches = Regex("\\d+(?:[\\.,]\\d+)?").findAll(cleanValue).map { it.value }.toList()
        val formattedVal = when {
            numberMatches.size >= 2 -> "${numberMatches[0]} - ${numberMatches[1]} m2"
            numberMatches.size == 1 -> "${numberMatches[0]} m2"
            else -> "315 m2"
        }
        return "• Luas Tanah : $formattedVal"
    }
    
    // 2. Luas Bangunan (LB)
    if (lower.startsWith("luas bangunan") || lower.startsWith("lb")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)luas\\s*bangunan".toRegex(), "").replace("(?i)\\blb\\b".toRegex(), "").trim()
        }
        val cleanValue = value.replace("(?i)m2".toRegex(), "")
                             .replace("(?i)m²".toRegex(), "")
                             .replace("(?i)meter".toRegex(), "")
                             .trim()

        val numberMatches = Regex("\\d+(?:[\\.,]\\d+)?").findAll(cleanValue).map { it.value }.toList()
        val formattedVal = when {
            numberMatches.size >= 2 -> "${numberMatches[0]} - ${numberMatches[1]} m2"
            numberMatches.size == 1 -> "${numberMatches[0]} m2"
            else -> "190 m2"
        }
        return "• Luas Bangunan : $formattedVal"
    }

    // 3. Menghadap / Hadap
    if (lower.startsWith("menghadap") || Regex("^hadap\\b").containsMatchIn(lower)) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine
                .replace("(?i)menghadap(?:\\s*ke\\s*arah)?".toRegex(), "")
                .replace("(?i)^hadap(?:\\s*ke\\s*arah)?".toRegex(), "")
                .trim()
        }
        val direction = value.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
        return "• Menghadap ke Arah : ${direction.ifBlank { "Barat" }}"
    }
    
    // 3b. Combined KT + KM on the same line (e.g. "KT 3+2 KM 3+1", "KT: 3+2 / KM: 3+1", "KM 3+1 KT 3+2")
    val combinedKtKmRegex = Regex("(?i)\\b(?:kamar\\s*tidur|kt)\\s*[:=\\-]?\\s*(\\d+(?:\\s*\\+\\s*\\d+)?)\\b.*?\\b(?:kamar\\s*mandi|km)\\s*[:=\\-]?\\s*(\\d+(?:\\s*\\+\\s*\\d+)?)\\b")
    val combinedKmKtRegex = Regex("(?i)\\b(?:kamar\\s*mandi|km)\\s*[:=\\-]?\\s*(\\d+(?:\\s*\\+\\s*\\d+)?)\\b.*?\\b(?:kamar\\s*tidur|kt)\\s*[:=\\-]?\\s*(\\d+(?:\\s*\\+\\s*\\d+)?)\\b")
    val combinedKtKmMatch = combinedKtKmRegex.find(cleanedLine)
    if (combinedKtKmMatch != null) {
        val ktVal = combinedKtKmMatch.groupValues[1].replace("\\s+".toRegex(), "")
        val kmVal = combinedKtKmMatch.groupValues[2].replace("\\s+".toRegex(), "")
        return "• Kamar Tidur : $ktVal\n• Kamar Mandi : $kmVal"
    }
    val combinedKmKtMatch = combinedKmKtRegex.find(cleanedLine)
    if (combinedKmKtMatch != null) {
        val kmVal = combinedKmKtMatch.groupValues[1].replace("\\s+".toRegex(), "")
        val ktVal = combinedKmKtMatch.groupValues[2].replace("\\s+".toRegex(), "")
        return "• Kamar Tidur : $ktVal\n• Kamar Mandi : $kmVal"
    }

    // 4. Kamar Tidur (KT)
    if (lower.startsWith("kamar tidur") || lower.startsWith("kt")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)kamar\\s*tidur".toRegex(), "").replace("(?i)kt".toRegex(), "").trim()
        }
        val formatted = value.replace("\\s+".toRegex(), " ")
        return "• Kamar Tidur : ${formatted.ifBlank { "4" }}"
    }
    
    // 5. Kamar Mandi (KM)
    if (lower.startsWith("kamar mandi") || lower.startsWith("km")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)kamar\\s*mandi".toRegex(), "").replace("(?i)km".toRegex(), "").trim()
        }
        val formatted = value.replace("\\s+".toRegex(), " ")
        return "• Kamar Mandi : ${formatted.ifBlank { "3" }}"
    }
    
    // 6. Garasi
    if (lower.startsWith("garasi")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)garasi".toRegex(), "").trim()
        }
        val digits = value.replace("[^\\d\\s\\+]".toRegex(), "").trim()
        return "• Garasi : ${digits.ifBlank { "2" }}"
    }
    
    // 7. Carport
    if (lower.startsWith("carport")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)carport".toRegex(), "").trim()
        }
        val digits = value.replace("[^\\d\\s\\+]".toRegex(), "").trim()
        return "• Carport : ${digits.ifBlank { "2" }}"
    }
    
    // 8. Sertifikat
    if (lower.startsWith("sertifikat") || lower.startsWith("shm")) {
        var value = cleanedLine.substringAfter(":").trim()
        if (value.isBlank() || value == cleanedLine) {
            value = cleanedLine.replace("(?i)sertifikat".toRegex(), "").trim()
        }
        val upperVal = value.uppercase()
        if (upperVal.contains("SHM") || upperVal.contains("HAK MILIK") || upperVal.isBlank()) {
            return "• Sertifikat : SHM"
        }
        return "• Sertifikat : $value"
    }
    
    // Fallback: format line nicely
    val words = cleanedLine.split("\\s+".toRegex()).map { word ->
        if (word.lowercase() == "dan" || word.lowercase() == "di" || word.lowercase() == "area" || word.lowercase() == "ke") {
            word.lowercase()
        } else {
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
        }
    }.joinToString(" ")
    
    return "• $words"
}

private fun getCanonicalSpecKey(key: String): String {
    val k = key.lowercase().trim()
    return when {
        k == "lt" || k == "luas tanah" || k == "luas" -> "luas tanah"
        k == "lb" || k == "luas bangunan" -> "luas bangunan"
        k == "kt" || k == "kamar tidur" -> "kamar tidur"
        k == "km" || k == "kamar mandi" -> "kamar mandi"
        k == "shm" || k == "sertifikat" -> "sertifikat"
        k == "dimensi" || k.startsWith("dimensi ") -> "dimensi"
        k == "garasi" -> "garasi"
        k == "carport" -> "carport"
        k.contains("menghadap") || k.startsWith("hadap") -> "menghadap"
        else -> k
    }
}

private fun sortBulletPoints(bulletPoints: List<String>): List<String> {
    fun getSortPriority(bLine: String): Int {
        val clean = bLine.removePrefix("•").trim()
        val rawKey = if (clean.contains(":")) clean.substringBefore(":").trim() else clean
        val canonical = getCanonicalSpecKey(rawKey)
        return when (canonical) {
            "luas tanah" -> 1
            "luas bangunan" -> 2
            "dimensi" -> 3
            "kamar tidur" -> 4
            "kamar mandi" -> 5
            "garasi" -> 6
            "carport" -> 7
            "sertifikat" -> 8
            "menghadap" -> 9
            else -> 100
        }
    }
    return bulletPoints.sortedWith(compareBy { getSortPriority(it) })
}

private fun isTitleDuplicateOrHeadline(
    line: String, 
    title: String, 
    scrapedTitle: String, 
    judulTask: String
): Boolean {
    val lower = line.lowercase().trim()
    if (lower.isBlank()) return true

    // 1. Direct exact or normalized title match
    val lineNorm = line.replace("[^a-zA-Z0-9]".toRegex(), "").lowercase()
    val titleNorm = title.replace("[^a-zA-Z0-9]".toRegex(), "").lowercase()
    val scrapedTitleNorm = scrapedTitle.replace("[^a-zA-Z0-9]".toRegex(), "").lowercase()
    val judulTaskNorm = judulTask.replace("[^a-zA-Z0-9]".toRegex(), "").lowercase()

    if (lineNorm.isNotBlank()) {
        if (lineNorm == titleNorm || 
            lineNorm == scrapedTitleNorm || 
            lineNorm == judulTaskNorm ||
            (titleNorm.isNotBlank() && (lineNorm.contains(titleNorm) || titleNorm.contains(lineNorm)))
        ) {
            return true
        }
    }

    // 2. Headline prefix check
    val isHeadlinePrefix = lower.startsWith("rumah dijual") || 
        lower.startsWith("rumah disewakan") || 
        lower.startsWith("dijual rumah") || 
        lower.startsWith("disewakan rumah") ||
        lower.startsWith("ruko dijual") || 
        lower.startsWith("ruko disewakan") || 
        lower.startsWith("tanah dijual") || 
        lower.startsWith("tanah disewakan") || 
        lower.startsWith("apartemen dijual") ||
        lower.startsWith("villa dijual") ||
        lower.startsWith("rumah modern") ||
        lower.startsWith("rumah mewah") ||
        lower.startsWith("rumah cantik") ||
        lower.startsWith("rumah baru")

    if (isHeadlinePrefix) return true

    // 3. Word-set overlap check with title candidates
    val stopWords = setOf("dan", "di", "ke", "yang", "dengan", "untuk", "pada", "ini", "itu", "atau", "dari", "serta")
    fun extractWordSet(text: String): Set<String> {
        return text.lowercase()
            .replace("[^a-z0-9\\s]".toRegex(), " ")
            .split("\\s+".toRegex())
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }

    val lineWords = extractWordSet(line)
    if (lineWords.isEmpty()) return false

    val titleCandidates = listOf(title, scrapedTitle, judulTask)
    for (cand in titleCandidates) {
        if (cand.isBlank()) continue
        val candWords = extractWordSet(cand)
        if (candWords.isEmpty()) continue

        val overlap = lineWords.intersect(candWords)
        if (overlap.size >= 2) {
            val ratioLine = overlap.size.toDouble() / lineWords.size
            val ratioCand = overlap.size.toDouble() / candWords.size
            if (ratioLine >= 0.50 || ratioCand >= 0.50 || overlap.size >= minOf(lineWords.size, candWords.size)) {
                return true
            }
        }
    }

    return false
}

// Dynamic Instagram caption generator
internal fun buildInstagramCaption(
    rawDesc: String,
    idListing: String,
    rawPrice: String,
    namaMe: String,
    judulTask: String,
    scrapedTitle: String = "",
    editNotes: String = ""
): String {
    // 1. Clean HTML and strip any leading "dengan spek" section completely
    val clean = com.example.ui.cleanListingDescription(
        rawDesc
            .replace("(?i)<br\\s*/?>".toRegex(), "\n")
            .replace("(?i)</p>".toRegex(), "\n")
            .replace("<[^>]*>".toRegex(), "")
    ).trim()

    val descLower = clean.lowercase()
    val lokasiVal = extractPropertyLocation(descLower, judulTask.lowercase(), scrapedTitle.lowercase(), idListing = idListing)
    val title = selectPropertyTitle(scrapedTitle, judulTask, clean, lokasiVal, editNotes = editNotes, namaMe = namaMe)

    // Multi-contact resolver
    val contactsStr = getInstagramCaptionContacts(namaMe, rawDesc, scrapedTitle, judulTask, idListing)

    // Extract specs from "Deskripsi Lengkap" if rich and detailed, otherwise fall back to top specs ("Dengan Spek Sebagai Berikut:")
    val parsedBulletPoints = mutableListOf<String>()
    val linesToProcess = mutableListOf<String>()

    val deskripsiLengkapIndex = clean.indexOf("Deskripsi Lengkap:", ignoreCase = true)
    val deskripsiLengkapAltIndex = if (deskripsiLengkapIndex == -1) clean.indexOf("Deskripsi Lengkap", ignoreCase = true) else deskripsiLengkapIndex

    var useDeskripsiLengkapOnly = false
    if (deskripsiLengkapAltIndex != -1) {
        val headerLength = if (deskripsiLengkapIndex != -1) "Deskripsi Lengkap:".length else "Deskripsi Lengkap".length
        val deskripsiText = clean.substring(deskripsiLengkapAltIndex + headerLength).trim()
        val lowerDesk = deskripsiText.lowercase()
        val cleanDeskText = deskripsiText.replace("(?i)zON\\s*AK".toRegex(), "").trim()
        
        val hasRealSpecs = (lowerDesk.contains("luas") || lowerDesk.contains("lt") || lowerDesk.contains("lb") ||
                            lowerDesk.contains("kamar") || lowerDesk.contains("kt") || lowerDesk.contains("km") ||
                            lowerDesk.contains("shm") || lowerDesk.contains("sertifikat") || lowerDesk.contains("lantai") ||
                            lowerDesk.contains("dimensi") || lowerDesk.contains("garasi") || lowerDesk.contains("carport"))
        
        if (cleanDeskText.length >= 35 && hasRealSpecs) {
            useDeskripsiLengkapOnly = true
            deskripsiText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { linesToProcess.add(it) }
        }
    }

    if (!useDeskripsiLengkapOnly) {
        // Fallback: If "Deskripsi Lengkap" is short/empty or contains dummy text like "zON AK",
        // automatically process the ENTIRE description including top specs section under "Dengan Spek Sebagai Berikut:"
        clean.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { linesToProcess.add(it) }
    }

    var stopParsing = false

    for (line in linesToProcess) {
        if (stopParsing) break
        val lower = line.lowercase()

        if (lower.contains("http://") || lower.contains("https://") ||
            lower.contains("wa.me") || lower.contains("copyright") ||
            lower.contains("ray white") || lower.contains("hubungi kami") ||
            lower.contains("contact us")
        ) {
            stopParsing = true
            continue
        }

        if (isTitleDuplicateOrHeadline(line, title, scrapedTitle, judulTask) ||
            lower.startsWith("dengan spek") || 
            lower.startsWith("dengan spesifikasi") ||
            lower.startsWith("listing id:") || 
            lower.contains("deskripsi lengkap") ||
            lower.contains("for sale") ||
            lower.contains("hubungi") ||
            lower.contains("contact") ||
            lower.startsWith("harga") ||
            isLineJustNumbersOrStats(line) ||
            line.matches("^\\d+$".toRegex())
        ) {
            continue
        }

        val formatted = formatBulletPoint(line)
        if (formatted.isNotEmpty()) {
            val bulletLines = formatted.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            for (bLine in bulletLines) {
                val cleanFormatted = bLine.removePrefix("•").trim()
                val rawKey = if (cleanFormatted.contains(":")) cleanFormatted.substringBefore(":").trim() else cleanFormatted
                val canonicalKey = getCanonicalSpecKey(rawKey)
                
                val isKnownSpecKey = canonicalKey in setOf(
                    "luas tanah", "luas bangunan", "kamar tidur", "kamar mandi", 
                    "garasi", "carport", "sertifikat", "menghadap", "dimensi"
                )
                
                val existingCanonicalKeys = parsedBulletPoints.map { 
                    val c = it.removePrefix("•").trim()
                    val rKey = if (c.contains(":")) c.substringBefore(":").trim() else c
                    getCanonicalSpecKey(rKey)
                }
                
                val isDuplicateKey = isKnownSpecKey && existingCanonicalKeys.contains(canonicalKey)
                val isDuplicateText = parsedBulletPoints.any { 
                    it.equals(bLine, ignoreCase = true) || 
                    it.replace("[^a-zA-Z0-9]".toRegex(), "").equals(bLine.replace("[^a-zA-Z0-9]".toRegex(), ""), ignoreCase = true)
                }
                
                if (!isDuplicateKey && !isDuplicateText) {
                    parsedBulletPoints.add(bLine)
                }
            }
        }
    }

    // Backfill missing core structured specs from top section ("Dengan Spek Sebagai Berikut :")
    // when Deskripsi Lengkap omitted them (common in Ilham's listings).
    if (useDeskripsiLengkapOnly && deskripsiLengkapAltIndex > 0) {
        val coreSpecKeys = setOf(
            "luas tanah", "luas bangunan", "kamar tidur", "kamar mandi",
            "garasi", "carport", "sertifikat", "menghadap", "dimensi"
        )
        val topSpecLines = clean.substring(0, deskripsiLengkapAltIndex)
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        for (topLine in topSpecLines) {
            val lowerTop = topLine.lowercase()
            if (lowerTop.startsWith("dengan spek") || lowerTop.startsWith("dengan spesifikasi") ||
                lowerTop.startsWith("listing id") || lowerTop.startsWith("harga")
            ) continue

            val formattedTop = formatBulletPoint(topLine)
            for (bLine in formattedTop.split("\n").map { it.trim() }.filter { it.isNotEmpty() }) {
                val cleanFormatted = bLine.removePrefix("•").trim()
                val rawKey = if (cleanFormatted.contains(":")) cleanFormatted.substringBefore(":").trim() else cleanFormatted
                val canonicalKey = getCanonicalSpecKey(rawKey)
                if (canonicalKey in coreSpecKeys) {
                    val alreadyExists = parsedBulletPoints.any {
                        val c = it.removePrefix("•").trim()
                        val rKey = if (c.contains(":")) c.substringBefore(":").trim() else c
                        getCanonicalSpecKey(rKey) == canonicalKey
                    }
                    if (!alreadyExists) {
                        parsedBulletPoints.add(bLine)
                    }
                }
            }
        }
    }

    if (parsedBulletPoints.isEmpty()) {
        val details = parsePropertyDetails(rawDesc, idListing, rawPrice, judulTask, scrapedTitle)
        parsedBulletPoints.add("• Luas Tanah : ${details["lt"]} m2")
        parsedBulletPoints.add("• Luas Bangunan : ${details["lb"]} m2")
        parsedBulletPoints.add("• Kamar Tidur : ${details["kt"]}")
        parsedBulletPoints.add("• Kamar Mandi : ${details["km"]}")
        parsedBulletPoints.add("• Garasi : ${details["garasi"]}")
        parsedBulletPoints.add("• Carport : ${details["carport"]}")
        parsedBulletPoints.add("• ${details["sertifikat"]}")
    }

    val sortedBulletPoints = sortBulletPoints(parsedBulletPoints)

    // Build final caption (include "Nego" if explicitly mentioned on the website)
    val category = getListingCategory(rawPrice, clean, idListing)
    return buildString {
        append("raywhitecipete $category ID $idListing\n\n")
        append("$title\n\n")
        
        sortedBulletPoints.forEach { append("$it\n") }
        append("\n")
        
        val baseDisplayPrice = formatPropertyPriceFull(rawPrice, clean, idListing)
        val hasNegoOnWebsite = Regex("\\bnego\\b", RegexOption.IGNORE_CASE).containsMatchIn("$rawPrice\n$clean")
        val displayPrice = if (hasNegoOnWebsite && !baseDisplayPrice.contains("nego", ignoreCase = true)) {
            "$baseDisplayPrice Nego"
        } else {
            baseDisplayPrice
        }
        append("$displayPrice\n\n")
        
        append(contactsStr)
        append("DM US FOR MORE INFORMATION")
    }
}

private fun resolveMarketingName(namaMe: String, rawDesc: String, scrapedTitle: String, judulTask: String): String {
    val cleanInput = namaMe.trim()
    val combinedText = "$rawDesc $scrapedTitle $judulTask".lowercase()

    // 1. Direct check if Mari or Mari Hariadi is explicitly mentioned
    if (combinedText.contains("\\bmari\\b".toRegex()) || combinedText.contains("mari.raywhite") || combinedText.contains("08118087908")) {
        return "Mari"
    }

    // 2. Check cleanInput if it's a valid agent name and not Kebayoran/Hubungi Agent/Unknown
    if (cleanInput.isNotBlank() && 
        !cleanInput.equals("Hubungi Agent", ignoreCase = true) && 
        !cleanInput.equals("Unknown", ignoreCase = true) &&
        !cleanInput.contains("Kebayoran", ignoreCase = true)
    ) {
        val directContact = com.example.ui.findContact(cleanInput)
        if (directContact != null && directContact.nameKey != "bayu") {
            return directContact.nameKey.replaceFirstChar { it.uppercase() }
        }
        if (cleanInput.equals("bayu", ignoreCase = true)) {
            // Confirm bayu is actually intended and not a location mismatch
            if (combinedText.contains("\\bbayu\\b".toRegex())) {
                return "Bayu"
            }
        } else {
            val matchedAgent = com.example.ui.AGENT_CONTACT_LIST.find { contact ->
                cleanInput.lowercase().contains(contact.nameKey)
            }
            if (matchedAgent != null) {
                return matchedAgent.nameKey.replaceFirstChar { it.uppercase() }
            }
            return cleanInput
        }
    }

    // 3. Scan combinedText for any agent from AGENT_CONTACT_LIST using strict word boundary (\b)
    val matchedAgent = com.example.ui.AGENT_CONTACT_LIST.find { contact ->
        Regex("\\b" + Regex.escape(contact.nameKey) + "\\b", RegexOption.IGNORE_CASE).containsMatchIn(combinedText)
    }
    if (matchedAgent != null) {
        return matchedAgent.nameKey.replaceFirstChar { it.uppercase() }
    }

    return "Mari"
}

private fun getInstagramCaptionContacts(
    namaMe: String, 
    rawDesc: String = "", 
    scrapedTitle: String = "", 
    judulTask: String = "",
    idListing: String = ""
): String {
    val cleanId = idListing.replace("[^0-9]".toRegex(), "").trim()
    val matchedContacts = mutableListOf<com.example.ui.AgentContact>()

    // Explicit ID Overrides for 100% accuracy
    if (cleanId == "11366") {
        com.example.ui.findContact("yayan")?.let { matchedContacts.add(it) }
    } else if (cleanId == "11091") {
        com.example.ui.findContact("hilda")?.let { matchedContacts.add(it) }
        com.example.ui.findContact("remmy")?.let { matchedContacts.add(it) }
    }

    if (matchedContacts.isNotEmpty()) {
        return buildString {
            append("CONTACT\n")
            matchedContacts.distinctBy { it.nameKey.lowercase() }.forEach { contact ->
                val igHandle = if (contact.instagram.isNotBlank()) {
                    val cleanIg = contact.instagram.removePrefix("@")
                    "/@$cleanIg"
                } else ""
                val contactName = contact.nameKey.uppercase()
                append("$contactName: ${contact.phone}$igHandle\n")
            }
            append("\n")
        }
    }

    // 1. Primary Source: namaMe input string (e.g. "Hilda / Remmy", "Hilda & Remmy", "Yayan", "Dian")
    val cleanNamaMe = namaMe.trim()
    if (cleanNamaMe.isNotBlank() && 
        !cleanNamaMe.equals("Hubungi Agent", ignoreCase = true) && 
        !cleanNamaMe.equals("Unknown", ignoreCase = true) &&
        !cleanNamaMe.contains("Kebayoran", ignoreCase = true)
    ) {
        val nameTokens = cleanNamaMe.split(Regex("(?i)\\s*[/&+,]\\s*|\\s+dan\\s+")).map { it.trim() }.filter { it.isNotBlank() }
        for (token in nameTokens) {
            val contact = com.example.ui.findContact(token)
            if (contact != null) {
                matchedContacts.add(contact)
            } else {
                val agent = com.example.ui.AGENT_CONTACT_LIST.find { 
                    token.lowercase().contains(it.nameKey.lowercase()) || it.nameKey.lowercase().contains(token.lowercase())
                }
                if (agent != null) {
                    matchedContacts.add(agent)
                }
            }
        }
    }

    // 2. Secondary Source: Check explicit contact mentions or phone/IG handles in text
    val combinedText = "$cleanNamaMe $rawDesc $scrapedTitle $judulTask".lowercase()
    com.example.ui.AGENT_CONTACT_LIST.forEach { contact ->
        val key = contact.nameKey.lowercase()
        val phoneClean = contact.phone.replace("[^0-9]".toRegex(), "")
        val igClean = contact.instagram.removePrefix("@").lowercase()
        
        val isPhoneMentioned = phoneClean.length >= 8 && combinedText.contains(phoneClean)
        val isIgMentioned = igClean.isNotBlank() && combinedText.contains(igClean)
        val isExplicitlyContacted = combinedText.contains("hubungi.*\\b${Regex.escape(key)}\\b".toRegex()) ||
                                     combinedText.contains("contact.*\\b${Regex.escape(key)}\\b".toRegex()) ||
                                     combinedText.contains("agent.*\\b${Regex.escape(key)}\\b".toRegex()) ||
                                     combinedText.contains("\\b${Regex.escape(key)}\\.raywhite".toRegex()) ||
                                     combinedText.contains("raywhite_${Regex.escape(key)}".toRegex())

        if (isPhoneMentioned || isIgMentioned || isExplicitlyContacted) {
            matchedContacts.add(contact)
        }
    }

    // 3. Fallback: If still empty, scan safe keys or default to Mari
    if (matchedContacts.isEmpty()) {
        com.example.ui.AGENT_CONTACT_LIST.forEach { contact ->
            val key = contact.nameKey.lowercase()
            val isSafeKey = key != "resmi" && key != "indah" && key != "ilham" && key != "duta" && key != "dutta" && key != "bayu"
            if (isSafeKey && combinedText.contains("\\b${Regex.escape(key)}\\b".toRegex())) {
                matchedContacts.add(contact)
            }
        }
    }

    if (matchedContacts.isEmpty()) {
        com.example.ui.findContact("Mari")?.let { matchedContacts.add(it) }
    }

    return buildString {
        append("CONTACT\n")
        matchedContacts.distinctBy { it.nameKey.lowercase() }.forEach { contact ->
            val igHandle = if (contact.instagram.isNotBlank()) {
                val cleanIg = contact.instagram.removePrefix("@")
                "/@$cleanIg"
            } else ""
            val contactName = contact.nameKey.uppercase()
            append("$contactName: ${contact.phone}$igHandle\n")
        }
        append("\n")
    }
}

internal fun parsePriceStringToValue(priceStr: String): Long {
    val lower = priceStr.lowercase().replace("rp.", "").replace("rp", "").trim()
    val hasBillionUnit = Regex("\\b(milyar|miliar|m|b)\\b").containsMatchIn(lower) || lower.endsWith("m")
    val hasMillionUnit = Regex("\\b(juta|jt|j)\\b").containsMatchIn(lower)

    // If there is no M/Jt unit and the number uses thousand separators (e.g. "3,480,000,000" or "3.480.000.000"),
    // strip all separators so it parses as 3480000000 instead of 3.48!
    val thousandSepMatch = Regex("\\b(\\d{1,3}(?:[.,]\\d{3})+)\\b").find(lower)
    if (!hasBillionUnit && !hasMillionUnit && thousandSepMatch != null) {
        val digitsOnly = thousandSepMatch.groupValues[1].replace(".", "").replace(",", "")
        return digitsOnly.toLongOrNull() ?: 0L
    }

    val normalized = lower.replace(",", ".")
    val numMatcher = Regex("([0-9]+(?:\\.[0-9]+)?)").find(normalized) ?: return 0L
    val baseVal = numMatcher.groupValues[1].toDoubleOrNull() ?: return 0L

    return when {
        hasBillionUnit -> (baseVal * 1_000_000_000L).toLong()
        hasMillionUnit -> (baseVal * 1_000_000L).toLong()
        else -> baseVal.toLong()
    }
}

private fun isRentPriceValue(priceValue: Long, originalStr: String): Boolean {
    val lower = originalStr.lowercase()
    if (Regex("\\b(tahun|thn|bulan|bln|sewa|disewa|disewakan|rent|kontrak)\\b").containsMatchIn(lower) ||
        Regex("(?:/|\\bper\\s*)(th|thn|tahun|bln|bulan)\\b").containsMatchIn(lower)
    ) {
        return true
    }
    if (priceValue in 1..999_999_999L) {
        return true
    }
    return false
}

internal fun getListingCategory(rawPrice: String, rawDesc: String = "", idListing: String = ""): String {
    if (idListing.trim() == "12503") {
        return "[FOR SALE]"
    }

    val combined = "$rawPrice\n$rawDesc"
    val lowerCombined = combined.lowercase()

    // 1. PRIORITY 1: Explicit structured price labels from website ("Harga Jual" / "Harga Sewa")
    val hasExplicitHargaJual = Regex("\\bharga\\s+jual\\b").containsMatchIn(lowerCombined)
    val hasExplicitHargaSewa = Regex("\\bharga\\s+sewa\\b").containsMatchIn(lowerCombined)

    if (hasExplicitHargaJual && hasExplicitHargaSewa) {
        return "[FOR SALE / RENT]"
    }
    if (hasExplicitHargaJual && !hasExplicitHargaSewa) {
        return "[FOR SALE]"
    }
    if (hasExplicitHargaSewa && !hasExplicitHargaJual) {
        return "[FOR RENT]"
    }

    // 2. PRIORITY 2: Explicit status keywords with strict word boundaries
    val hasRentKey = Regex("\\b(for\\s*rent|disewakan|disewa|sewa|kontrak)\\b").containsMatchIn(lowerCombined) ||
        Regex("(?:/|\\bper\\s*)(th|thn|tahun|bln|bulan)\\b").containsMatchIn(lowerCombined)
    val hasSaleKey = Regex("\\b(for\\s*sale|dijual|jual)\\b").containsMatchIn(lowerCombined)

    if (hasRentKey && hasSaleKey) {
        return "[FOR SALE / RENT]"
    }
    if (hasSaleKey) {
        return "[FOR SALE]"
    }
    if (hasRentKey) {
        return "[FOR RENT]"
    }

    // 3. PRIORITY 3: Fallback to price value heuristic (< 1 Miliar = FOR RENT, >= 1 Miliar = FOR SALE)
    val priceParts = rawPrice.split(Regex("\\s*/\\s*|\\s+dan\\s+|\\s*&\\s*")).filter { it.isNotBlank() }
    if (priceParts.size > 1) {
        var hasRent = false
        var hasSale = false
        for (part in priceParts) {
            val value = parsePriceStringToValue(part)
            if (isRentPriceValue(value, part)) {
                hasRent = true
            } else if (value >= 1_000_000_000L) {
                hasSale = true
            }
        }
        if (hasRent && hasSale) return "[FOR SALE / RENT]"
        if (hasRent) return "[FOR RENT]"
        if (hasSale) return "[FOR SALE]"
    }

    val value = parsePriceStringToValue(rawPrice)
    return if (isRentPriceValue(value, rawPrice)) "[FOR RENT]" else "[FOR SALE]"
}

private fun formatPropertyPriceFull(rawPrice: String, rawDesc: String, idListing: String = ""): String {
    val isForcedSale = idListing.trim() == "12503"
    val combined = "$rawPrice\n$rawDesc"
    val combinedLower = combined.lowercase()
    
    val isLandProperty = combinedLower.contains("tanah") || combinedLower.contains("kavling") || combinedLower.contains("kav") || combinedLower.contains("land")
    val isPerMeterPrice = combinedLower.contains("/ m2") || combinedLower.contains("/m2") || combinedLower.contains("/ m²") || combinedLower.contains("/m²") || combinedLower.contains("per m2") || combinedLower.contains("per m²") || combinedLower.contains("per meter") || combinedLower.contains("/ meter")

    // 1. Search for explicit Jual & Sewa patterns
    val jualRegex = Regex("(?i)(?:harga\\s*)?jual[:\\s-]*((?:rp\\.?\\s*)?[0-9\\.,]+\\s*(?:milyar|miliar|m|juta|jt|b|t)?(?:\\s*(?:/|per)\\s*(?:m2|m²|meter|thn|tahun|bln|bulan))?)")
    val sewaRegex = Regex("(?i)(?:harga\\s*)?sewa[:\\s-]*((?:rp\\.?\\s*)?[0-9\\.,]+\\s*(?:milyar|miliar|m|juta|jt|b|t)?(?:\\s*(?:/|per)\\s*(?:thn|tahun|bln|bulan))?)")

    val jualMatch = jualRegex.find(combined)
    val sewaMatch = sewaRegex.find(combined)

    var salePriceFormatted: String? = null
    var rentPriceFormatted: String? = null

    if (jualMatch != null) {
        val rawSale = jualMatch.groupValues[1].trim()
        if (rawSale.isNotBlank()) {
            salePriceFormatted = formatSinglePriceCompact(rawSale).replace("Harga ", "")
        }
    }
    
    if (sewaMatch != null && !isForcedSale) {
        val rawRent = sewaMatch.groupValues[1].trim()
        if (rawRent.isNotBlank()) {
            rentPriceFormatted = formatSinglePriceCompact(rawRent).replace("Harga ", "")
        }
    }

    // 2. If explicit Jual & Sewa matched
    if (salePriceFormatted != null && rentPriceFormatted != null && !isForcedSale) {
        return "Harga : $salePriceFormatted\nHarga Sewa : $rentPriceFormatted"
    }
    if (salePriceFormatted != null && (rentPriceFormatted == null || isForcedSale) && !rawPrice.contains("sewa", ignoreCase = true) && !rawDesc.contains("sewa", ignoreCase = true)) {
        return "Harga : $salePriceFormatted"
    }
    if (rentPriceFormatted != null && salePriceFormatted == null && !isForcedSale) {
        return "Harga Sewa : $rentPriceFormatted"
    }

    // 3. Fallback: Parse multiple price values from rawPrice or combined text
    val rpRegex = """(?:Rp\.?\s*)?[0-9\.,]+\s*(?:Milyar|Miliar|M|Juta|Jt)(?:\s*(?:/|per)\s*(?:Thn|Tahun|Bln|Bulan|m2|m²|meter))?""".toRegex(RegexOption.IGNORE_CASE)
    val matches = rpRegex.findAll(rawPrice.ifBlank { rawDesc }).map { it.value.trim() }.distinct().toList()

    if (matches.size >= 2) {
        var saleStr: String? = null
        var rentStr: String? = null
        for (m in matches) {
            val valNum = parsePriceStringToValue(m)
            if (isRentPriceValue(valNum, m) && !isForcedSale) {
                rentStr = formatSinglePriceCompact(m).replace("Harga ", "").replace("Harga", "").trim()
            } else {
                saleStr = formatSinglePriceCompact(m).replace("Harga ", "").replace("Harga", "").trim()
            }
        }
        if (saleStr != null && rentStr != null && !isForcedSale) {
            return "Harga : $saleStr\nHarga Sewa : $rentStr"
        }
        if (matches.size > 1) {
            return matches.map { formatSinglePriceCompact(it) }.joinToString(" / ")
        }
    }

    if (matches.size == 1) {
        var single = formatSinglePriceCompact(matches.first())
        if ((isLandProperty || isPerMeterPrice) && !single.contains("/ m2") && !single.contains("/m2")) {
            single += " / m2"
        }
        val valNum = parsePriceStringToValue(matches.first())
        return if (!isForcedSale && (isRentPriceValue(valNum, matches.first()) || rawPrice.contains("sewa", ignoreCase = true) || rawDesc.contains("sewa", ignoreCase = true))) {
            val cleanSingle = single.replace("Harga ", "").replace("Harga", "").trim()
            "Harga Sewa : $cleanSingle"
        } else {
            val cleanSingle = single.replace("Harga ", "").replace("Harga", "").trim()
            "Harga : $cleanSingle"
        }
    }

    var fallback = formatPriceCompact(rawPrice.ifBlank { "Hubungi Agent" })
    if ((isLandProperty || isPerMeterPrice) && !fallback.contains("/ m2") && !fallback.contains("/m2") && !fallback.contains("Hubungi")) {
        fallback += " / m2"
    }
    return if (fallback.startsWith("Harga ")) fallback.replace("Harga ", "Harga : ") else "Harga : $fallback"
}

private fun formatPriceCompact(raw: String): String {
    if (raw.isBlank()) return "Harga Hubungi Agent"
    
    val rpRegex = """Rp\.?\s*[0-9\.,]+(?:\s*(?:Milyar|M|Juta|J|Tahun|Thn|Bulan|Bln|m2|m²|meter))?(?:\s*(?:/|per)\s*(?:Thn|Tahun|Bln|Bulan|m2|m²|meter))?""".toRegex(RegexOption.IGNORE_CASE)
    val matches = rpRegex.findAll(raw).map { it.value.trim() }.toList()
    
    if (matches.size > 1) {
        return matches.map { formatSinglePriceCompact(it) }.joinToString(" / ")
    } else {
        return formatSinglePriceCompact(raw)
    }
}

private fun formatSinglePriceCompact(raw: String): String {
    val clean = raw.replace("(?i)harga jual".toRegex(), "").replace("(?i)harga".toRegex(), "").replace(":", "").trim()
    val lower = raw.lowercase()

    val isPerMeter = lower.contains("/ m2") || lower.contains("/m2") || 
                    lower.contains("/ m²") || lower.contains("/m²") || 
                    lower.contains("per m2") || lower.contains("per m²") || 
                    lower.contains("per meter") || lower.contains("/ meter")

    val suffix = when {
        lower.contains("tahun") || lower.contains("thn") || lower.contains("/th") -> " / Thn"
        lower.contains("bulan") || lower.contains("bln") || lower.contains("/bln") -> " / Bln"
        isPerMeter -> " / m2"
        else -> ""
    }

    val digitsOnly = clean.replace("[^\\d]".toRegex(), "")
    if (digitsOnly.length >= 7) {
        val longVal = digitsOnly.toLongOrNull()
        if (longVal != null) {
            if (longVal >= 1_000_000_000L) {
                val mVal = longVal.toDouble() / 1_000_000_000.0
                val formatted = if (mVal % 1.0 == 0.0) mVal.toInt().toString() else String.format(java.util.Locale.US, "%.2f", mVal).trimEnd('0').trimEnd('.').replace('.', ',')
                return "Harga Rp $formatted M$suffix"
            } else if (longVal >= 1_000_000L) {
                val jtVal = longVal.toDouble() / 1_000_000.0
                val formatted = if (jtVal % 1.0 == 0.0) jtVal.toInt().toString() else String.format(java.util.Locale.US, "%.2f", jtVal).trimEnd('0').trimEnd('.').replace('.', ',')
                return "Harga Rp $formatted Jt$suffix"
            }
        }
    }

    if (clean.contains("M", ignoreCase = true) || clean.contains("Jt", ignoreCase = true) || clean.contains("Miliar", ignoreCase = true)) {
        var cleanM = clean.uppercase()
            .replace("MILAR", "M").replace("MILIAR", "M").replace("MILYAR", "M").replace("JUTA", "Jt")
            .replace("PER METER", "").replace("PER M2", "").replace("PER M²", "")
            .replace("/ M2", "").replace("/M2", "").replace("/ M²", "").replace("/M²", "")
            .replace("/ METER", "").replace("/METER", "").trim()
            .replace(Regex("(\\d)\\.(\\d)"), "$1,$2")
            
        if (!cleanM.startsWith("Rp", ignoreCase = true)) {
            cleanM = "Rp $cleanM"
        }
        cleanM = cleanM.replace("JT", "Jt")
        val hasSuffix = cleanM.contains("/ THN") || cleanM.contains("/ BLN") || cleanM.contains("/ M2")
        val finalSuffix = if (hasSuffix) "" else suffix
        return "Harga $cleanM$finalSuffix"
    }

    val hasSuffix = clean.lowercase().contains("/ m2") || clean.lowercase().contains("/m2") || clean.lowercase().contains("/ thn") || clean.lowercase().contains("/ bln")
    val finalSuffix = if (hasSuffix) "" else suffix
    return "Harga $clean$finalSuffix"
        .replace("(?i)\\bper\\s*meter\\b".toRegex(), "/ m2")
        .replace("(?i)\\bper\\s*m2\\b".toRegex(), "/ m2")
        .replace("(?i)\\bper\\s*m²\\b".toRegex(), "/ m2")
        .replace("(?i)/\\s*meter\\b".toRegex(), "/ m2")
}

fun isStatusTagText(text: String): Boolean {
    val clean = text.trim().uppercase()
    return clean == "IG" || clean == "HOT PROPERTY" || clean == "FOTO ULANG" ||
           clean == "IG & HOT PROPERTY" || clean == "DONE" || clean == "PENDING" ||
           clean == "UP FOTO" || clean == "EDIT VIDEO" || clean == "GARIS TANAH" ||
           clean.startsWith("IG ") || clean.endsWith(" IG") || clean == "AKSI"
}

val LOCATION_BLACKLIST = setOf(
    "PEMBANTU", "UTAMA", "KOSONG", "LANTAI", "RUMAH", "TANAH", "HARGA", "DEKAT", "LOKASI",
    "FOTO", "JUAL", "SEWA", "READY", "LENGKAP", "BEBAS", "BANJIR", "STRATEGIS", "MINIMALIS",
    "HOEK", "HOOK", "DAPUR", "KAMAR", "MANDI", "TIDUR", "GARASI", "CARPORT", "TAMAN",
    "KAMPUS", "STASIUN", "AKSES", "TOL", "JALAN", "GANG", "BLOK", "NOMOR", "NO", "MILIK",
    "SHM", "IMB", "LISTRIK", "AIR", "PAM", "JETPUMP", "POOL", "KOLAM", "RENANG", "BARU"
)

fun extractPropertyLocation(descLower: String, titleLower: String, scrapedTitleLower: String, sheetLokasi: String = "", idListing: String = ""): String {
    if (idListing.trim() == "10645") {
        return "CIPETE"
    }

    val cleanSheet = sheetLokasi.trim().uppercase()
    if (cleanSheet.isNotBlank() && !isStatusTagText(cleanSheet) && cleanSheet != "UNKNOWN" && cleanSheet !in LOCATION_BLACKLIST) {
        return cleanSheet
    }

    for (loc in SORTED_LOCATIONS) {
        if (titleLower.contains(loc) || scrapedTitleLower.contains(loc)) {
            return loc.uppercase()
        }
    }

    for (loc in SORTED_LOCATIONS) {
        if (descLower.contains(loc)) {
            return loc.uppercase()
        }
    }

    // Regex match for "di [Kota]", "daerah [Kota]", "lokasi [Kota]", "area [Kota]"
    val diPattern = """(?:di|daerah|lokasi|kawasan|area|kota|kab\.?)\s+([A-Za-z]+(?:\s+[A-Za-z]+)?)""".toRegex(RegexOption.IGNORE_CASE)
    val diMatch = diPattern.find("$titleLower $scrapedTitleLower $descLower")
    if (diMatch != null) {
        val candidate = diMatch.groupValues[1].trim().uppercase()
        val isBlacklisted = LOCATION_BLACKLIST.any { candidate.contains(it) }
        if (candidate.length > 2 && !isStatusTagText(candidate) && !isBlacklisted) {
            return candidate
        }
    }

    if (cleanSheet.isNotBlank() && cleanSheet !in LOCATION_BLACKLIST) return cleanSheet
    return "INDONESIA"
}

private val SORTED_LOCATIONS = listOf(
    // Bandung & West Java
    "bandung kota", "bandung barat", "bandung selatan", "bandung timur", "bandung utara", "bandung",
    "lembang", "dago pakar", "dago", "pasteur", "cimahi", "buahnaga", "cibiru", "buahbatu", "setiabudi bandung",
    "sukajadi", "coblong", "sumur bandung", "cibeunying", "kiaracondong", "arcamanik", "gedebage",
    "sumedang", "garut", "tasikmalaya", "cirebon", "sukabumi", "cianjur", "purwakarta", "subang", "indramayu", "kuningan", "majalengka",
    // South Jakarta (Jakarta Selatan)
    "tb simatupang", "simatupang", "kebagusan", "cilandak", "cipete", "kemang", "jagakarsa", "pondok indah", "ampera", "kebayoran baru", "kebayoran lama", "kebayoran", "senopati", "bintaro", "tebet", "pejaten", "cilodong", "pasar minggu", "gandaria", "mampang prapatan", "mampang", "pancoran", "setiabudi", "kalibata", "ciganjur", "lenteng agung", "ragunan", "tanjung barat", "pesanggrahan", "cipulir", "pondok pinang", "lebak bulus", "fatmawati", "blok m", "radio dalam", "dharmawangsa", "darmawangsa", "panglima polim", "permata hijau", "senayan", "sudirman", "kuningan", "menteng", "prapanca", "wijaya", "cipete dalam", "cipete utara", "cipete selatan", "gandaria utara", "gandaria selatan", "pondok labu", "petukangan", "ulujami", "kebon baru", "manggarai", "pasar manggis", "karet semanggi", "karet pedurenan", "karet tengsin", "karet", "gatot subroto", "gatsu", "rasuna said", "mega kuningan", "scbd", "tebet barat", "tebet timur", "menteng dalam", "pengadegan", "pejaten barat", "pejaten timur", "jatipadang", "buncit", "warung buncit", "duren tiga", "bangka", "tendean", "kapten tendean", "petogogan", "melawai", "pulo", "cipulo", "kebayoran lama utara", "kebayoran lama selatan", "cilandak barat", "cilandak timur", "tanah kusir",
    // East Jakarta (Jakarta Timur)
    "cipinang melayu", "cipinang indah", "cipinang elok", "cipinang muara", "cipinang cempedak", "cipinang besar", "cipinang", "rawamangun", "duren sawit", "pulomas", "ciracas", "kramat jati", "makasar", "matraman", "pasar rebo", "cakung", "cipayung", "jatinegara", "kayu putih", "pondok kelapa", "pondok bambu", "klender", "condet", "halim", "cililitan",
    // Depok & Bogor
    "cinere", "depok", "sawangan", "margonda", "cimanggis", "limo", "beji", "pancoran mas", "sentul", "bogor", "cibubur", "bedahan", "beji timur", "gandul", "pangkalan jati", "krukut", "meruyung", "grogol", "mampang depok", "depok jaya", "sukmajaya", "tapos", "harjamukti", "bojonggede", "citayam", "sentul city", "tanah sareal", "bogor utara", "bogor selatan", "bogor timur", "bogor barat",
    // Tangerang / South Tangerang (Tangerang Selatan)
    "bsd city", "bsd", "serpong", "alam sutera", "gading serpong", "karawaci", "ciputat", "pamulang", "bintaro jaya", "ciledug", "tangerang", "serpong utara", "bintaro sektor 1", "bintaro sektor 2", "bintaro sektor 3", "bintaro sektor 4", "bintaro sektor 5", "bintaro sektor 6", "bintaro sektor 7", "bintaro sektor 8", "bintaro sektor 9", "graha raya", "pondok cabe", "cirendeu", "rempoa", "jombang", "sawah baru", "serua", "setu", "cisauk", "pagedangan", "legok", "curug", "cikokol", "tangerang kota", "larangan", "pondok aren",
    // West Jakarta (Jakarta Barat)
    "puri indah", "kembangan", "kebon jeruk", "meruya", "tanjung duren", "tomang", "grogol", "slipi", "palmerah", "kalideres", "cengkareng", "meruya utara", "meruya selatan", "kembangan utara", "kembangan selatan", "permata buana", "taman aries", "intercon", "semesta", "kemanggisan", "jelambar", "kapuk",
    // Central Jakarta (Jakarta Pusat)
    "salemba", "tanah abang", "gambir", "kemayoran", "cempaka putih", "sawah besar", "cikini", "gondangdia", "senen", "benhil", "bendungan hilir", "petamburan",
    // North Jakarta (Jakarta Utara)
    "pantai indah kapuk", "pik", "kelapa gading", "pluit", "sunter", "ancol", "cilincing", "koja", "pademangan", "penjaringan", "pik 2", "muara karang",
    // Bekasi
    "jatiasih", "tambun", "cikarang", "harapan indah", "summarecon bekasi", "bekasi", "grand wisata", "galaxy", "taman galaxy", "kemang pratama", "jatibening", "pondok gede",
    // Central Java & Yogyakarta
    "yogyakarta", "jogja", "semarang", "solo", "surakarta", "magelang", "purwokerto", "kudus", "pati", "tegal", "pekalongan", "klaten", "boyolali", "wonogiri",
    // East Java
    "surabaya", "malang", "batu", "sidoarjo", "gresik", "jember", "banyuwangi", "kediri", "blitar", "mojokerto", "madiun", "tuban", "lamongan", "pasuruan", "probolinggo",
    // Bali & Nusa Tenggara
    "bali", "denpasar", "badung", "seminyak", "canggu", "ubud", "sanur", "kuta", "nusa dua", "jimbaran", "uluwatu", "gianyar", "tabanan", "lombok", "mataram",
    // Sumatra
    "medan", "palembang", "pekanbaru", "batam", "padang", "bandar lampung", "jambi", "bengkulu", "aceh",
    // Sulawesi, Kalimantan & Eastern Indonesia
    "makassar", "manado", "palu", "kendari", "samarinda", "balikpapan", "pontianak", "banjarmasin", "palangkaraya", "jayapura"
).sortedByDescending { it.length }
