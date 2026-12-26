package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademyBranch
import com.example.data.AcademyFormat
import com.example.data.AcademicStream
import com.example.data.FeeStatus
import com.example.data.StudentRecord
import com.example.ui.components.AcademyCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademyTheme

private enum class DirectoryLevel {
    BRANCHES,
    CLASSES,
    STREAMS,
    STUDENTS
}

@Composable
fun AdminStudentDirectoryTab(
    students: List<StudentRecord>,
    busy: Boolean,
    onSelectStudent: (StudentRecord) -> Unit,
    onAddStudent: () -> Unit,
    onRemindPendingFees: (List<StudentRecord>) -> Unit,
    razorpayConfigured: Boolean = false,
    razorpayMode: String = "test",
    pendingOnlinePayments: List<com.example.data.OnlinePaymentLog> = emptyList(),
    onOpenRazorpaySetup: () -> Unit = {},
    onVerifyOnlinePayment: (com.example.data.OnlinePaymentLog, StudentRecord) -> Unit = { _, _ -> },
    onDeclineOnlinePayment: (com.example.data.OnlinePaymentLog) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedBranch by remember { mutableStateOf<AcademyBranch?>(null) }
    var selectedGrade by remember { mutableStateOf<Int?>(null) }
    var selectedStream by remember { mutableStateOf<AcademicStream?>(null) }
    var showFlatList by remember { mutableStateOf(false) }
    var feeFilter by remember { mutableStateOf<FeeStatus?>(null) }

    val currentLevel = remember(query, selectedBranch, selectedGrade, selectedStream, showFlatList) {
        when {
            query.isNotBlank() || showFlatList -> DirectoryLevel.STUDENTS
            selectedBranch == null -> DirectoryLevel.BRANCHES
            selectedGrade == null -> DirectoryLevel.CLASSES
            selectedStream == null -> DirectoryLevel.STREAMS
            else -> DirectoryLevel.STUDENTS
        }
    }

    fun stepBack() {
        feeFilter = null
        when {
            query.isNotBlank() -> query = ""
            showFlatList -> showFlatList = false
            selectedStream != null -> selectedStream = null
            selectedGrade != null -> selectedGrade = null
            selectedBranch != null -> selectedBranch = null
        }
    }

    val canStepBack = query.isNotBlank() || showFlatList || selectedBranch != null
    BackHandler(enabled = canStepBack) {
        stepBack()
    }

    val branchStudents = remember(students, selectedBranch) {
        if (selectedBranch == null) students else students.filter { it.branchEnum == selectedBranch }
    }
    val gradeStudents = remember(branchStudents, selectedGrade) {
        if (selectedGrade == null) branchStudents else branchStudents.filter { it.gradeInt == selectedGrade }
    }
    val scopedStudents = remember(gradeStudents, selectedStream, showFlatList) {
        when {
            showFlatList && selectedStream == null -> gradeStudents
            selectedStream != null -> gradeStudents.filter { it.streamEnum == selectedStream }
            else -> gradeStudents
        }
    }
    val searchedStudents = remember(scopedStudents, students, query) {
        val base = if (query.isNotBlank()) students else scopedStudents
        base.filter { s ->
            query.isBlank() ||
                s.fullName.contains(query, ignoreCase = true) ||
                s.studentPhone.contains(query) ||
                s.parentPhone.contains(query) ||
                s.rollNumber.contains(query, ignoreCase = true) ||
                s.branchEnum.shortLabel.contains(query, ignoreCase = true) ||
                s.streamEnum.label.contains(query, ignoreCase = true) ||
                "${s.gradeInt}th".contains(query, ignoreCase = true)
        }.sortedBy { it.fullName.lowercase() }
    }
    val finalStudents = remember(searchedStudents, feeFilter) {
        if (feeFilter == null) searchedStudents else searchedStudents.filter { it.feeStatusEnum == feeFilter }
    }

    Column(modifier = modifier) {
        // Persistent header + search + breadcrumb bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canStepBack) {
                    IconButton(
                        onClick = { stepBack() },
                        modifier = Modifier.testTag("directory_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Go back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Students & Fees",
                        style = MaterialTheme.typography.headlineLarge,
                        maxLines = 1
                    )
                    Text(
                        text = when (currentLevel) {
                            DirectoryLevel.BRANCHES -> "Step 1: Choose a branch to browse students"
                            DirectoryLevel.CLASSES -> "Step 2: Choose a class in ${selectedBranch?.shortLabel.orEmpty()}"
                            DirectoryLevel.STREAMS -> "Step 3: Choose a stream in Class ${selectedGrade ?: 0}"
                            DirectoryLevel.STUDENTS -> if (query.isNotBlank()) {
                                "Search results across all branches"
                            } else {
                                "Tap any student for details, receipts & fees"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Razorpay online fee setup & verification banner
            androidx.compose.material3.OutlinedButton(
                onClick = onOpenRazorpaySetup,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_razorpay_setup_btn")
            ) {
                Text(
                    if (razorpayConfigured) "Razorpay Online Fees (${razorpayMode.uppercase()}) • Manage"
                    else "Connect Razorpay Online Tuition Payments"
                )
            }

            if (pendingOnlinePayments.isNotEmpty()) {
                AcademyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Online Payments to Verify (${pendingOnlinePayments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademyTheme.semantic.warning
                        )
                        pendingOnlinePayments.take(4).forEach { log ->
                            val targetStudent = students.firstOrNull { it.id == log.studentId }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.studentName} • ${AcademyFormat.formatInr(log.amountInr)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${log.paymentId} • ${log.installmentLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    androidx.compose.material3.TextButton(
                                        onClick = { onDeclineOnlinePayment(log) },
                                        enabled = !busy
                                    ) { Text("Fail") }
                                    androidx.compose.material3.Button(
                                        onClick = { if (targetStudent != null) onVerifyOnlinePayment(log, targetStudent) },
                                        enabled = !busy && targetStudent != null,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Verify") }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) feeFilter = null
                },
                label = { Text("Search any student, roll no., phone") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_search_input")
            )

            // Interactive Breadcrumbs
            if (selectedBranch != null || showFlatList) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BreadcrumbChip(
                        label = "Branches",
                        active = false,
                        onClick = {
                            selectedBranch = null
                            selectedGrade = null
                            selectedStream = null
                            showFlatList = false
                            feeFilter = null
                        },
                        testTag = "breadcrumb_branches"
                    )
                    if (selectedBranch != null) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BreadcrumbChip(
                            label = selectedBranch!!.shortLabel,
                            active = selectedGrade == null && !showFlatList,
                            onClick = {
                                selectedGrade = null
                                selectedStream = null
                                showFlatList = false
                                feeFilter = null
                            },
                            testTag = "breadcrumb_branch"
                        )
                    }
                    if (selectedGrade != null) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BreadcrumbChip(
                            label = "Class $selectedGrade",
                            active = selectedStream == null && !showFlatList,
                            onClick = {
                                selectedStream = null
                                showFlatList = false
                                feeFilter = null
                            },
                            testTag = "breadcrumb_class"
                        )
                    }
                    if (selectedStream != null) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BreadcrumbChip(
                            label = selectedStream!!.label,
                            active = true,
                            onClick = { },
                            testTag = "breadcrumb_stream"
                        )
                    } else if (showFlatList) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BreadcrumbChip(
                            label = "All Students",
                            active = true,
                            onClick = { },
                            testTag = "breadcrumb_all_students"
                        )
                    }
                }
            }
        }

        val transitionKey = "${currentLevel.name}_${selectedBranch?.name}_${selectedGrade}_${selectedStream?.name}_${showFlatList}_${query.isNotBlank()}"
        AnimatedContent(
            targetState = transitionKey,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 8 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 8 })
            },
            label = "directory_level_transition",
            modifier = Modifier.weight(1f)
        ) { _ ->
            when (currentLevel) {
                DirectoryLevel.BRANCHES -> {
                    BranchPickerList(
                        students = students,
                        onSelectBranch = { branch ->
                            selectedBranch = branch
                            selectedGrade = null
                            selectedStream = null
                            showFlatList = false
                            feeFilter = null
                        },
                        onViewAllStudents = {
                            selectedBranch = null
                            selectedGrade = null
                            selectedStream = null
                            showFlatList = true
                            feeFilter = null
                        }
                    )
                }

                DirectoryLevel.CLASSES -> {
                    val branch = selectedBranch ?: return@AnimatedContent
                    ClassPickerList(
                        branch = branch,
                        branchStudents = branchStudents,
                        onSelectGrade = { grade ->
                            selectedGrade = grade
                            selectedStream = null
                            showFlatList = false
                            feeFilter = null
                        },
                        onViewAllInBranch = {
                            showFlatList = true
                            feeFilter = null
                        }
                    )
                }

                DirectoryLevel.STREAMS -> {
                    val branch = selectedBranch ?: return@AnimatedContent
                    val grade = selectedGrade ?: return@AnimatedContent
                    StreamPickerList(
                        branch = branch,
                        grade = grade,
                        gradeStudents = gradeStudents,
                        onSelectStream = { stream ->
                            selectedStream = stream
                            showFlatList = false
                            feeFilter = null
                        },
                        onViewAllInClass = {
                            showFlatList = true
                            feeFilter = null
                        }
                    )
                }

                DirectoryLevel.STUDENTS -> {
                    StudentsFeeResultList(
                        searchedStudents = searchedStudents,
                        finalStudents = finalStudents,
                        feeFilter = feeFilter,
                        onFeeFilterChange = { feeFilter = it },
                        busy = busy,
                        onSelectStudent = onSelectStudent,
                        onAddStudent = onAddStudent,
                        onRemindPendingFees = onRemindPendingFees
                    )
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    TextButton(
        onClick = onClick,
        enabled = !active,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) AcademyTheme.semantic.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun BranchPickerList(
    students: List<StudentRecord>,
    onSelectBranch: (AcademyBranch) -> Unit,
    onViewAllStudents: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(AcademyBranch.entries, key = { it.name }) { branch ->
            val list = students.filter { it.branchEnum == branch }
            val due = list.sumOf { it.pendingFee }
            val classCount = list.map { it.gradeInt }.distinct().size
            val accent = when (branch) {
                AcademyBranch.GGC -> AcademyTheme.semantic.info
                AcademyBranch.GOTA -> AcademyTheme.semantic.goldAccent
                AcademyBranch.NEW_RANIP -> AcademyTheme.semantic.success
            }
            val accentBg = when (branch) {
                AcademyBranch.GGC -> AcademyTheme.semantic.infoContainer
                AcademyBranch.GOTA -> AcademyTheme.semantic.goldContainer
                AcademyBranch.NEW_RANIP -> AcademyTheme.semantic.successContainer
            }

            DirectoryNavigationCard(
                icon = Icons.Rounded.LocationOn,
                iconTint = accent,
                iconBg = accentBg,
                title = branch.label,
                subtitle = if (list.isEmpty()) {
                    "${branch.badgeLabel} • No students yet"
                } else {
                    "${branch.badgeLabel} • $classCount active class(es)"
                },
                countText = "${list.size} student${if (list.size == 1) "" else "s"}",
                dueAmount = due,
                showDue = list.isNotEmpty(),
                onClick = { onSelectBranch(branch) },
                testTag = "dir_branch_${branch.name.lowercase()}"
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onViewAllStudents,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dir_view_all_students_btn")
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("View All Students (${students.size})")
            }
        }
    }
}

@Composable
private fun ClassPickerList(
    branch: AcademyBranch,
    branchStudents: List<StudentRecord>,
    onSelectGrade: (Int) -> Unit,
    onViewAllInBranch: () -> Unit
) {
    val gradeRows = remember { (6..12).toList().chunked(2) }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(gradeRows, key = { it.joinToString("_") }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { grade ->
                    val list = branchStudents.filter { it.gradeInt == grade }
                    val due = list.sumOf { it.pendingFee }
                    val streamSummary = if (grade in 11..12) {
                        "Sci • Com • Hum"
                    } else {
                        "Foundation"
                    }
                    AcademyCard(
                        onClick = { onSelectGrade(grade) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 96.dp)
                            .testTag("dir_class_${branch.name.lowercase()}_$grade")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Class $grade",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Class $grade",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = streamSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${list.size} student${if (list.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (list.isNotEmpty()) AcademyTheme.semantic.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (list.isNotEmpty() && due > 0L) {
                                    Text(
                                        text = "Due ${AcademyFormat.formatInr(due)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcademyTheme.semantic.danger
                                    )
                                } else if (list.isNotEmpty()) {
                                    Text(
                                        text = "Paid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcademyTheme.semantic.success
                                    )
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onViewAllInBranch,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dir_view_all_branch_btn")
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("View All in ${branch.shortLabel} (${branchStudents.size})")
            }
        }
    }
}

@Composable
private fun StreamPickerList(
    branch: AcademyBranch,
    grade: Int,
    gradeStudents: List<StudentRecord>,
    onSelectStream: (AcademicStream) -> Unit,
    onViewAllInClass: () -> Unit
) {
    val streamsToShow = remember(grade, gradeStudents) {
        val base = AcademicStream.availableForGrade(grade).toMutableList()
        gradeStudents.map { it.streamEnum }.distinct().forEach { st ->
            if (st !in base) base.add(st)
        }
        base
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(streamsToShow, key = { it.name }) { stream ->
            val list = gradeStudents.filter { it.streamEnum == stream }
            val due = list.sumOf { it.pendingFee }
            val boardBreakdown = list.groupBy { it.boardEnum.shortLabel }
                .entries
                .joinToString(" • ") { "${it.value.size} ${it.key}" }
            val (icon, tint, bg) = when (stream) {
                AcademicStream.SCIENCE -> Triple(
                    Icons.Rounded.Science,
                    AcademyTheme.semantic.info,
                    AcademyTheme.semantic.infoContainer
                )
                AcademicStream.COMMERCE -> Triple(
                    Icons.Rounded.AccountBalance,
                    AcademyTheme.semantic.goldAccent,
                    AcademyTheme.semantic.goldContainer
                )
                AcademicStream.HUMANITIES -> Triple(
                    Icons.Rounded.MenuBook,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.tertiaryContainer
                )
                AcademicStream.FOUNDATION -> Triple(
                    Icons.Rounded.School,
                    AcademyTheme.semantic.success,
                    AcademyTheme.semantic.successContainer
                )
            }

            DirectoryNavigationCard(
                icon = icon,
                iconTint = tint,
                iconBg = bg,
                title = "${stream.label} Stream",
                subtitle = if (boardBreakdown.isNotBlank()) {
                    "${branch.shortLabel} • Class $grade • $boardBreakdown"
                } else {
                    "${branch.shortLabel} • Class $grade • No students yet"
                },
                countText = "${list.size} student${if (list.size == 1) "" else "s"}",
                dueAmount = due,
                showDue = list.isNotEmpty(),
                onClick = { onSelectStream(stream) },
                testTag = "dir_stream_${stream.name.lowercase()}"
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onViewAllInClass,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dir_view_all_class_btn")
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("View All Class $grade Students (${gradeStudents.size})")
            }
        }
    }
}

@Composable
private fun DirectoryNavigationCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    countText: String,
    dueAmount: Long,
    showDue: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    AcademyCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = countText,
                        color = AcademyTheme.semantic.goldAccent,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    if (showDue) {
                        StatusPill(
                            text = if (dueAmount > 0L) "Due ${AcademyFormat.formatInr(dueAmount)}" else "All Paid",
                            color = if (dueAmount > 0L) AcademyTheme.semantic.danger else AcademyTheme.semantic.success,
                            containerColor = if (dueAmount > 0L) AcademyTheme.semantic.dangerContainer else AcademyTheme.semantic.successContainer
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudentsFeeResultList(
    searchedStudents: List<StudentRecord>,
    finalStudents: List<StudentRecord>,
    feeFilter: FeeStatus?,
    onFeeFilterChange: (FeeStatus?) -> Unit,
    busy: Boolean,
    onSelectStudent: (StudentRecord) -> Unit,
    onAddStudent: () -> Unit,
    onRemindPendingFees: (List<StudentRecord>) -> Unit
) {
    val totalCollected = remember(searchedStudents) { searchedStudents.sumOf { it.paidFee } }
    val totalPending = remember(searchedStudents) { searchedStudents.sumOf { it.pendingFee } }
    val pendingList = remember(finalStudents) { finalStudents.filter { it.pendingFee > 0L } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (searchedStudents.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${searchedStudents.size} Student${if (searchedStudents.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Paid ${AcademyFormat.formatInr(totalCollected)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AcademyTheme.semantic.success
                            )
                            Text(
                                text = "Due ${AcademyFormat.formatInr(totalPending)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (totalPending > 0L) AcademyTheme.semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = feeFilter == null,
                        onClick = { onFeeFilterChange(null) },
                        label = { Text("All (${searchedStudents.size})") }
                    )
                    FeeStatus.entries.forEach { st ->
                        val count = searchedStudents.count { it.feeStatusEnum == st }
                        FilterChip(
                            selected = feeFilter == st,
                            onClick = { onFeeFilterChange(st) },
                            label = { Text("${st.label} ($count)") }
                        )
                    }
                }
                if (pendingList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onRemindPendingFees(pendingList) },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bulk_fee_reminder_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Remind Pending Fees (${pendingList.size})")
                    }
                }
            }
        }

        if (finalStudents.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No students in this group",
                    subtitle = "Enroll a student here or navigate back to pick another class or stream.",
                    icon = Icons.Rounded.Groups,
                    actionLabel = "Enroll Student",
                    onAction = onAddStudent
                )
            }
        } else {
            items(finalStudents, key = { it.id }) { student ->
                val pillColor = when (student.feeStatusEnum) {
                    FeeStatus.PAID -> AcademyTheme.semantic.success
                    FeeStatus.PARTIAL -> AcademyTheme.semantic.warning
                    FeeStatus.PENDING -> AcademyTheme.semantic.danger
                }
                val pillBg = when (student.feeStatusEnum) {
                    FeeStatus.PAID -> AcademyTheme.semantic.successContainer
                    FeeStatus.PARTIAL -> AcademyTheme.semantic.warningContainer
                    FeeStatus.PENDING -> AcademyTheme.semantic.dangerContainer
                }
                AcademyCard(
                    onClick = { onSelectStudent(student) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    AcademyFormat.batchDisplayLabel(
                                        student.boardEnum,
                                        student.gradeInt,
                                        student.streamEnum,
                                        student.branchEnum
                                    ) + if (student.rollNumber.isNotBlank()) " • #${student.rollNumber}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(student.feeStatusEnum.label, pillColor, pillBg)
                        }
                        Text(
                            "Student: ${student.studentPhone} • Parent: ${student.parentPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Paid ${AcademyFormat.formatInr(student.paidFee)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AcademyTheme.semantic.success
                            )
                            Text(
                                "Due ${AcademyFormat.formatInr(student.pendingFee)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (student.pendingFee > 0) AcademyTheme.semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
