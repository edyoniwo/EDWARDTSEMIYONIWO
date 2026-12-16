package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CourseRecord
import com.example.model.CourseStatus
import com.example.model.DevicePlatform
import com.example.model.EnrollmentStatus
import com.example.model.ProgramLevel
import com.example.model.StudentRecord
import com.example.model.parseEnumOrDefault
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicsScreen(
    students: List<StudentRecord>,
    courses: List<CourseRecord>,
    isWideLayout: Boolean,
    onAddStudent: (String, String, String, ProgramLevel, Double, Int, EnrollmentStatus, String, DevicePlatform) -> Unit,
    onBumpAttendance: (StudentRecord, Int) -> Unit,
    onDeleteStudent: (StudentRecord) -> Unit,
    onAddCourse: (String, String, String, String, String, Int, Int, CourseStatus) -> Unit,
    onAdjustCourseAttendance: (CourseRecord, Int) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Students, 1 = Courses
    var searchQuery by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf<DevicePlatform?>(null) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddCourseDialog by remember { mutableStateOf(false) }

    val filteredStudents = remember(students, searchQuery, platformFilter) {
        students.filter { s ->
            val matchesQuery = searchQuery.isBlank() ||
                s.fullName.contains(searchQuery, ignoreCase = true) ||
                s.studentCode.contains(searchQuery, ignoreCase = true) ||
                s.department.contains(searchQuery, ignoreCase = true)
            val matchesPlatform = platformFilter == null || s.devicePlatform == platformFilter!!.name
            matchesQuery && matchesPlatform
        }
    }

    val filteredCourses = remember(courses, searchQuery) {
        courses.filter { c ->
            searchQuery.isBlank() ||
                c.title.contains(searchQuery, ignoreCase = true) ||
                c.courseCode.contains(searchQuery, ignoreCase = true) ||
                c.instructor.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isWideLayout) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = selectedSection == 0,
                            onClick = { selectedSection = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("Students (${students.size})")
                        }
                        SegmentedButton(
                            selected = selectedSection == 1,
                            onClick = { selectedSection = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("Courses (${courses.size})")
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            if (selectedSection == 0) showAddStudentDialog = true else showAddCourseDialog = true
                        },
                        modifier = Modifier.testTag("academics_add_button")
                    ) {
                        Icon(
                            imageVector = if (selectedSection == 0) Icons.Rounded.PersonAdd else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedSection == 0) "Enroll" else "Course")
                    }
                } else {
                    Text(
                        text = "Academic Operations (${students.size} Students • ${courses.size} Courses)",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddStudentDialog = true },
                            modifier = Modifier.testTag("academics_add_button")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enroll Student")
                        }
                        Button(
                            onClick = { showAddCourseDialog = true },
                            modifier = Modifier.testTag("academics_add_course_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Schedule Course")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search students, courses, IDs, faculty...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("academics_search_input")
            )

            if (isWideLayout || selectedSection == 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = platformFilter == null,
                        onClick = { platformFilter = null },
                        label = { Text("All Devices") }
                    )
                    DevicePlatform.entries.forEach { plat ->
                        FilterChip(
                            selected = platformFilter == plat,
                            onClick = { platformFilter = if (platformFilter == plat) null else plat },
                            label = { Text(plat.label) }
                        )
                    }
                }
            }
        }

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Student Roster (${filteredStudents.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (filteredStudents.isEmpty()) {
                        item {
                            EmptyAcademicsCard(
                                title = "No student records match",
                                subtitle = "Enroll a student or load sample campus records from Overview."
                            )
                        }
                    } else {
                        items(filteredStudents, key = { it.id }) { student ->
                            StudentCard(
                                student = student,
                                onBumpAttendance = { delta -> onBumpAttendance(student, delta) },
                                onDelete = { onDeleteStudent(student) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Courses & Live Attendance (${filteredCourses.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (filteredCourses.isEmpty()) {
                        item {
                            EmptyAcademicsCard(
                                title = "No courses scheduled",
                                subtitle = "Tap Schedule Course to create a class schedule and live attendance roster."
                            )
                        }
                    } else {
                        items(filteredCourses, key = { it.id }) { course ->
                            CourseCard(
                                course = course,
                                onAdjustAttendance = { delta -> onAdjustCourseAttendance(course, delta) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedSection == 0) {
                    if (filteredStudents.isEmpty()) {
                        item {
                            EmptyAcademicsCard(
                                title = "No student records match",
                                subtitle = "Enroll a student or load sample campus records from Overview."
                            )
                        }
                    } else {
                        items(filteredStudents, key = { it.id }) { student ->
                            StudentCard(
                                student = student,
                                onBumpAttendance = { delta -> onBumpAttendance(student, delta) },
                                onDelete = { onDeleteStudent(student) }
                            )
                        }
                    }
                } else {
                    if (filteredCourses.isEmpty()) {
                        item {
                            EmptyAcademicsCard(
                                title = "No courses scheduled",
                                subtitle = "Tap + Course to create a class schedule and live attendance roster."
                            )
                        }
                    } else {
                        items(filteredCourses, key = { it.id }) { course ->
                            CourseCard(
                                course = course,
                                onAdjustAttendance = { delta -> onAdjustCourseAttendance(course, delta) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddStudentDialog) {
        AddStudentDialog(
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { code, name, dept, level, gpa, att, status, advisor, platform ->
                onAddStudent(code, name, dept, level, gpa, att, status, advisor, platform)
                showAddStudentDialog = false
            }
        )
    }

    if (showAddCourseDialog) {
        AddCourseDialog(
            onDismiss = { showAddCourseDialog = false },
            onConfirm = { code, title, inst, slot, room, enrolled, cap, status ->
                onAddCourse(code, title, inst, slot, room, enrolled, cap, status)
                showAddCourseDialog = false
            }
        )
    }
}

@Composable
private fun StudentCard(
    student: StudentRecord,
    onBumpAttendance: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val status = parseEnumOrDefault(student.enrollmentStatus, EnrollmentStatus.ACTIVE)
    val platform = parseEnumOrDefault(student.devicePlatform, DevicePlatform.CROSS_PLATFORM)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = student.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${student.studentCode}  •  ${student.department}",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Advisor: ${student.advisorName}  •  Device: ${platform.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "GPA ${"%.2f".format(student.gpa)}  •  Attendance ${student.attendanceRate}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onBumpAttendance(-2) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease attendance", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onBumpAttendance(2) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase attendance", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove student",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseCard(
    course: CourseRecord,
    onAdjustAttendance: (Int) -> Unit
) {
    val status = parseEnumOrDefault(course.status, CourseStatus.OPEN)
    val ratio = if (course.enrolledCount > 0) course.attendanceToday.toFloat() / course.enrolledCount.toFloat() else 0f
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "${course.courseCode} — ${course.title}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${course.instructor}  •  ${course.scheduleSlot} (${course.room})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Present today: ${course.attendanceToday}/${course.enrolledCount} (Cap ${course.capacity})",
                    style = MaterialTheme.typography.bodySmall
                )
                Row {
                    IconButton(onClick = { onAdjustAttendance(-1) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Mark absent", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onAdjustAttendance(1) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Mark present", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAcademicsCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddStudentDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, ProgramLevel, Double, Int, EnrollmentStatus, String, DevicePlatform) -> Unit
) {
    var code by remember { mutableStateOf("STU-2026-205") }
    var name by remember { mutableStateOf("") }
    var dept by remember { mutableStateOf("Computer Science") }
    var advisor by remember { mutableStateOf("Dr. Edward Yoniwo") }
    var gpaText by remember { mutableStateOf("3.80") }
    var platform by remember { mutableStateOf(DevicePlatform.CROSS_PLATFORM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Student Code") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true)
                OutlinedTextField(value = advisor, onValueChange = { advisor = it }, label = { Text("Advisor") }, singleLine = true)
                OutlinedTextField(value = gpaText, onValueChange = { gpaText = it }, label = { Text("GPA (0.0 - 4.0)") }, singleLine = true)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DevicePlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gpa = gpaText.toDoubleOrNull()?.coerceIn(0.0, 4.0) ?: 3.5
                    onConfirm(code, name, dept, ProgramLevel.UNDERGRAD, gpa, 96, EnrollmentStatus.ACTIVE, advisor, platform)
                },
                enabled = name.trim().length >= 2 && code.trim().length >= 3
            ) {
                Text("Enroll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCourseDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Int, Int, CourseStatus) -> Unit
) {
    var code by remember { mutableStateOf("SEC-505") }
    var title by remember { mutableStateOf("") }
    var instructor by remember { mutableStateOf("Dr. Edward Yoniwo") }
    var slot by remember { mutableStateOf("Mon / Wed 14:00") }
    var room by remember { mutableStateOf("LAB-201") }
    var enrolledText by remember { mutableStateOf("28") }
    var capText by remember { mutableStateOf("40") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Course") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true)
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor") }, singleLine = true)
                OutlinedTextField(value = slot, onValueChange = { slot = it }, label = { Text("Schedule") }, singleLine = true)
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = enrolledText, onValueChange = { enrolledText = it }, label = { Text("Enrolled") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = capText, onValueChange = { capText = it }, label = { Text("Capacity") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cap = (capText.toIntOrNull() ?: 40).coerceIn(1, 1000)
                    val enr = (enrolledText.toIntOrNull() ?: 25).coerceIn(0, cap)
                    onConfirm(code, title, instructor, slot, room, enr, cap, CourseStatus.OPEN)
                },
                enabled = title.trim().length >= 2 && code.trim().length >= 2
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
