package cm.naxa.app

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal data class WorkspaceDestination(
    val label: String,
    val outlined: ImageVector,
    val filled: ImageVector = outlined
)

internal data class WorkspaceAction(val label: String, val onClick: () -> Unit)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun NaxaWorkspaceScaffold(
    title: String,
    destinations: List<WorkspaceDestination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    menuActions: List<WorkspaceAction>,
    drawerActions: List<WorkspaceAction> = emptyList(),
    showBottomBar: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    val english = LocalWorkspaceEnglish.current
    val locale=StoreLocale.current
    fun translated(label: String) = if(locale=="fr") workspaceLabel(label,english) else
        storeText(label,locale).let { if(it==label && locale=="en") workspaceLabel(label,true) else it }
    var help by rememberSaveable { mutableStateOf(false) }
    if (help) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { help=false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
            Surface(Modifier.fillMaxSize()) { NativeHelp { help=false } }
        }
    }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val workspaceFocus = LocalFocusManager.current
    fun select(index: Int) {
        workspaceFocus.clearFocus()
        if (index != selected) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        onSelect(index)
    }
    val primary = destinations.take(4)
    val secondary = destinations.drop(4)
    val activeLabel = destinations.getOrNull(selected)?.label
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    var depth by remember(selected, title, threshold) { mutableFloatStateOf(0f) }
    // Observe only vertical movement actually consumed by the page. Never take over a gesture.
    val headerScroll = remember(selected, title, threshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y != 0f || available.y > 0f) {
                    depth = if (available.y > 0f) 0f else (depth - consumed.y / threshold).coerceIn(0f, 1f)
                }
                return Offset.Zero
            }
        }
    }
    ModalNavigationDrawer(
        drawerState = drawer,
        // Leave the system edge free for predictive back.
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            ModalDrawerSheet(drawerState=drawer,modifier=Modifier.testTag("workspace_drawer").semantics { paneTitle=translated("Menu de navigation") },drawerContainerColor = NaxaBackground) {
                val drawerScroll = rememberScrollState()
                Column(Modifier.imePadding().verticalScroll(drawerScroll).padding(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (title == "NAXA+") NaxaBrandWordmark() else Text(ui(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.weight(0.1f))
                        AppearanceButton()
                    }
                    HorizontalDivider(Modifier.padding(bottom = 12.dp))
                    val actions=LocalModules.current + drawerActions
                    var filter by remember { mutableStateOf("") }
                    val focus=LocalFocusManager.current
                    var opened by remember { mutableStateOf(false) }
                    LaunchedEffect(drawer.isOpen) {
                        if(drawer.isOpen) opened=true
                        else if(opened) {
                            filter=""
                            focus.clearFocus()
                            opened=false
                            drawerScroll.scrollTo(0)
                        }
                    }
                    fun matches(label:String) = label.matchesNaxaQuery(filter) || translated(label).matchesNaxaQuery(filter)
                    if (secondary.size+actions.size+menuActions.size>5) {
                        OutlinedTextField(filter,{filter=it.take(80)},Modifier.fillMaxWidth().padding(bottom=12.dp),
                            label={ Text(translated("Trouver un service")) },singleLine=true,shape=MaterialTheme.shapes.extraLarge,
                            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions=KeyboardActions(onDone={focus.clearFocus()}),
                            leadingIcon={Icon(Icons.Rounded.Search,null)},
                            trailingIcon={if(filter.isNotEmpty()) IconButton({filter=""}) {Icon(Icons.Rounded.Close,translated("Effacer"))}})
                    }
                    // Search also reaches primary destinations and overflow actions.
                    val extraActions = menuActions.filter { candidate ->
                        actions.none { it.label==candidate.label } && destinations.none { it.label==candidate.label }
                    }
                    if(filter.isNotBlank()) {
                        primary.forEachIndexed { index,destination ->
                            if(matches(destination.label)) NavigationDrawerItem(
                                label={ Text(translated(destination.label)) },selected=selected==index,
                                icon={ Icon(destination.icon(index==selected),null) },
                                onClick={ select(index);scope.launch {drawer.close()} })
                        }
                        extraActions.filter {matches(it.label)}.forEach { action ->
                            NavigationDrawerItem(label={Text(translated(action.label))},selected=false,
                                onClick={scope.launch {drawer.close();action.onClick()}})
                        }
                    }
                    if(destinations.none {matches(it.label)} && extraActions.none {matches(it.label)} &&
                        actions.none {matches(it.label)} && !matches("Centre d’aide"))
                        WorkEmpty(translated("Aucun service trouvé"))
                    secondary.forEachIndexed { offset, destination ->
                        if(!matches(destination.label)) return@forEachIndexed
                        val index = offset + primary.size
                        NavigationDrawerItem(
                            modifier=Modifier.testTag("workspace_more_$index"),
                            label = { Text(translated(destination.label)) },
                            icon = { Icon(destination.icon(index == selected), null) },
                            selected = index == selected,
                            onClick = { select(index); scope.launch { drawer.close() } }
                        )
                    }
                    if(matches("Centre d’aide") && actions.none { it.label=="Centre d’aide" } &&
                        secondary.none { it.label=="Centre d’aide" }) NavigationDrawerItem(label = { Text(translated("Centre d’aide")) },
                        icon = { Icon(Icons.Rounded.HelpOutline, null) }, selected = false,
                        onClick = { scope.launch { drawer.close(); help = true } })
                    actions.filter {matches(it.label)}.forEach { action ->
                        NavigationDrawerItem(
                            label = { Text(translated(action.label)) },
                            icon = if(action.label=="Centre d’aide") { { Icon(Icons.Rounded.HelpOutline,null) } } else null,
                            selected = false,
                            onClick = { scope.launch { drawer.close(); action.onClick() } }
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp && maxHeight >= 410.dp
            val tight = maxWidth < 360.dp
            val tabLabelWidth = ((maxWidth - (if (tight) 8.dp else 24.dp)) / primary.size.coerceAtLeast(1) - 4.dp)
                .coerceIn(48.dp, 112.dp)
            val iconsOnly = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
            Scaffold(
                modifier=Modifier.imePadding().semantics {
                    paneTitle = activeLabel?.let(::translated) ?: title
                },
                containerColor = NaxaBackground,
                topBar = {
                    Surface(
                        color = lerp(NaxaBackground, NaxaCard, depth),
                        shadowElevation = (depth * 3f).dp
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { workspaceFocus.clearFocus(); scope.launch { drawer.open() } },
                                modifier = Modifier.size(48.dp).semantics { contentDescription = translated("Ouvrir le menu") }
                            ) {
                                val ink = NaxaGreen
                                Canvas(Modifier.size(24.dp)) {
                                    val stroke = 2.4.dp.toPx()
                                    drawLine(ink, Offset(2.dp.toPx(), 8.dp.toPx()), Offset(22.dp.toPx(), 8.dp.toPx()), stroke, StrokeCap.Round)
                                    drawLine(ink, Offset(2.dp.toPx(), 16.dp.toPx()), Offset(15.dp.toPx(), 16.dp.toPx()), stroke, StrokeCap.Round)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                if (title == "NAXA+") {
                                    NaxaBrandWordmark()
                                } else {
                                    Text(
                                        title, style = MaterialTheme.typography.titleLarge, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (activeLabel != null && activeLabel != title && (selected >= primary.size || iconsOnly || title != "NAXA+")) {
                                    Text(translated(activeLabel), Modifier.semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                                        color = NaxaGreen, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (menuActions.isNotEmpty()) Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = translated("Plus d’actions"))
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    menuActions.forEach { action ->
                                        DropdownMenuItem(text = { Text(translated(action.label)) }, onClick = {
                                            menuOpen = false
                                            action.onClick()
                                        })
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && primary.isNotEmpty()) {
                        // Keep system padding while the navigation itself is retracted.
                        Box(Modifier.navigationBarsPadding()) {
                            AnimatedVisibility(
                                visible = showBottomBar && !WindowInsets.isImeVisible,
                                enter = slideInVertically(navigationSpring()) { it },
                                exit = slideOutVertically(navigationSpring()) { it }
                            ) {
                                Surface(
                                    Modifier.padding(horizontal = if (tight) 4.dp else 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(100.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shadowElevation = 6.dp
                                ) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        windowInsets = WindowInsets(0, 0, 0, 0)
                                    ) {
                                        primary.forEachIndexed { index, destination ->
                                            NavigationBarItem(
                                                modifier=Modifier.testTag("workspace_tab_$index"),
                                                selected = selected == index,
                                                onClick = { select(index) },
                                                icon = {
                                                    val size by animateFloatAsState(if(selected==index)1.12f else 1f,
                                                        navigationSpring(),label="Destination active")
                                                    Icon(destination.icon(selected == index), if (iconsOnly) translated(destination.label) else null,
                                                        Modifier.graphicsLayer { scaleX=size; scaleY=size })
                                                },
                                                label = if (iconsOnly) null else ({ Text(translated(destination.label),
                                                    modifier = Modifier.requiredWidth(tabLabelWidth),
                                                    style = if (tight || translated(destination.label).length > 9) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                                                    maxLines = if (translated(destination.label).contains(' ')) 2 else 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis) }),
                                                colors = NavigationBarItemDefaults.colors(
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedIconColor = NaxaGreen
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { insets ->
                if (useRail && primary.isNotEmpty()) {
                    Row(Modifier.fillMaxSize().padding(insets)) {
                        NavigationRail(containerColor = NaxaCard, windowInsets = WindowInsets(0, 0, 0, 0)) {
                            primary.forEachIndexed { index, destination ->
                                NavigationRailItem(
                                    modifier=Modifier.testTag("workspace_tab_$index"),
                                    selected = selected == index,
                                    onClick = { select(index) },
                                    icon = { Icon(destination.icon(selected == index), if(iconsOnly) translated(destination.label) else null) },
                                    label = if(iconsOnly) null else ({ Text(translated(destination.label), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis) })
                                )
                            }
                        }
                        Box(Modifier.weight(1f).nestedScroll(headerScroll)) { content(PaddingValues()) }
                    }
                } else {
                    Box(Modifier.fillMaxSize().nestedScroll(headerScroll)) { content(insets) }
                }
            }
        }
    }
}

private fun WorkspaceDestination.icon(selected: Boolean) = if (selected) filled else outlined

private fun <T> navigationSpring() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

@Composable
internal fun NaxaActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, navigationSpring(), label = "tilePress")
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale },
        shape = shape,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else NaxaCard
    ) {
        val haptic=androidx.compose.ui.platform.LocalHapticFeedback.current
        Row(
            Modifier.fillMaxWidth().heightIn(min=56.dp).clickable(interactionSource = interaction, indication = ripple(),
                role=androidx.compose.ui.semantics.Role.Button) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            }.padding(horizontal=16.dp,vertical=12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment=Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(15.dp),
                color = if (highlighted) NaxaPalette.sun else MaterialTheme.colorScheme.primaryContainer) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(9.dp),
                    tint = if (highlighted) NaxaPalette.ink else NaxaGreen)
            }
            Column(Modifier.weight(1f)) {
                Text(ui(title), style = MaterialTheme.typography.titleMedium, color = NaxaInk)
                if(subtitle.isNotBlank()) Text(ui(subtitle), style = MaterialTheme.typography.bodyMedium, color = NaxaMuted)
            }
            Icon(Icons.Rounded.ChevronRight,null,tint=NaxaGreen)
        }
    }
}

@Composable
internal fun NaxaLoadingRows(modifier: Modifier = Modifier, label: String = "Chargement") {
    val motionEnabled = android.animation.ValueAnimator.areAnimatorsEnabled()
    val alpha = if (motionEnabled) {
        val animation = rememberInfiniteTransition(label = "loadingRows")
        val pulse by animation.animateFloat(
            initialValue = 0.52f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(tween(680), RepeatMode.Reverse),
            label = "loadingPulse"
        )
        pulse
    } else 0.75f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(ui(label), Modifier.semantics { liveRegion=LiveRegionMode.Polite; progressBarRangeInfo=ProgressBarRangeInfo.Indeterminate }, style = MaterialTheme.typography.labelLarge)
        Surface(
            Modifier.fillMaxWidth().height(64.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
        ) {}
        Surface(
            Modifier.fillMaxWidth(.72f).height(24.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)
        ) {}
    }
}

/** Announce one current operation without reading identifiers or inventing a percentage. */
@Composable
internal fun NaxaOperationProgress(label: String) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
        liveRegion = LiveRegionMode.Polite
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(ui(label), style = MaterialTheme.typography.labelLarge, color = NaxaInk)
        LinearProgressIndicator(Modifier.fillMaxWidth().clearAndSetSemantics {})
    }
}

@Composable
internal fun NaxaOperationNotice(message: String) {
    if (message.isBlank()) return
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(ui(message), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(14.dp),
            style = MaterialTheme.typography.bodyMedium, color = NaxaInk)
    }
}
