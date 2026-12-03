package com.example.data.repository

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DirectionsRailway
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WorkspacePremium
import com.example.R
import com.example.core.model.CategoryCurriculumContent
import com.example.core.model.ServiceStatus
import com.example.core.model.StudyCategory
import com.example.core.model.StudyCategoryGroup
import com.example.core.model.StudyLessonItem
import com.example.core.model.StudyMockTestItem
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

interface StudyCatalogRepository {
    val contentSyncStatus: ServiceStatus
    fun getCategories(): List<StudyCategory>
    fun getCategoryById(id: String): StudyCategory?
    fun getCompetitiveShortcuts(): List<StudyCategory>
    fun isLiveCurriculumSupported(categoryId: String): Boolean = false
    fun observeContentSyncStatus(): Flow<ServiceStatus> = flowOf(contentSyncStatus)
    suspend fun ensureSeededCurriculumForSupportedTracks(): Result<Unit> = Result.success(Unit)
    suspend fun getCategoryCurriculum(categoryId: String): Result<CategoryCurriculumContent?> =
        Result.success(null)
}

class DefaultStudyCatalogRepository : StudyCatalogRepository {

    override val contentSyncStatus: ServiceStatus = ServiceStatus.PendingConfiguration(
        serviceName = "Curriculum & Study Content Backend",
        summary = "Category structure is active locally. Live lessons, mock tests, and cloud progress sync require a backend database."
    )

    private val categories = listOf(
        StudyCategory(
            id = "class_6_12",
            title = "Class 6–12",
            subtitle = "Foundation to Senior Secondary NCERT & Core Subjects",
            group = StudyCategoryGroup.SCHOOL_BOARDS,
            icon = Icons.Rounded.School,
            syllabusTopics = listOf("Mathematics", "Science", "Social Studies", "Physics & Chemistry", "Biology")
        ),
        StudyCategory(
            id = "up_board",
            title = "UP Board",
            subtitle = "UPMSP Syllabus, Hindi & English Medium Chapters",
            group = StudyCategoryGroup.SCHOOL_BOARDS,
            icon = Icons.Rounded.MenuBook,
            syllabusTopics = listOf("Class 10 Board Prep", "Class 12 Science & Arts", "Model Papers", "Chapter Summaries")
        ),
        StudyCategory(
            id = "cbse",
            title = "CBSE",
            subtitle = "NCERT Solutions, Case Studies & Board Blueprints",
            group = StudyCategoryGroup.SCHOOL_BOARDS,
            icon = Icons.Rounded.AutoStories,
            syllabusTopics = listOf("NCERT Exercises", "Sample Question Papers", "Competency Questions", "Formula Sheets")
        ),
        StudyCategory(
            id = "ssc",
            title = "SSC",
            subtitle = "CGL, CHSL, MTS & GD Tier-1 and Tier-2 Practice",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.WorkspacePremium,
            syllabusTopics = listOf("Quantitative Aptitude", "General Intelligence", "English Comprehension", "General Awareness"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "railway",
            title = "Railway",
            subtitle = "RRB NTPC, Group D, ALP & Technician Prep",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.DirectionsRailway,
            syllabusTopics = listOf("RRB Arithmetic", "General Science", "Reasoning", "Current Affairs"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "banking",
            title = "Banking",
            subtitle = "IBPS PO/Clerk, SBI & RBI Quantitative & Reasoning",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.AccountBalance,
            syllabusTopics = listOf("Data Interpretation", "Puzzles & Seating", "Banking Awareness", "Financial English"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "upsc",
            title = "UPSC",
            subtitle = "CSE Prelims, Mains GS Papers & Essay Strategy",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.Gavel,
            syllabusTopics = listOf("Indian Polity", "Modern History", "Economy & Environment", "CSAT & Answer Writing"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "state_pcs",
            title = "State PCS",
            subtitle = "UPPSC, BPSC, MPPSC & State Civil Services",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.Badge,
            syllabusTopics = listOf("State Special GK", "General Studies", "Current Events", "Previous Year Analysis"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "police",
            title = "Police",
            subtitle = "Constable, SI & Law Enforcement Exam Modules",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.Shield,
            syllabusTopics = listOf("Basic Law & Constitution", "Numerical Ability", "Mental Aptitude", "Hindi / Language"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "defence",
            title = "Defence",
            subtitle = "NDA, CDS, AFCAT & Agniveer Written Preparation",
            group = StudyCategoryGroup.COMPETITIVE_EXAMS,
            icon = Icons.Rounded.MilitaryTech,
            syllabusTopics = listOf("NDA Mathematics", "GAT Science & Polity", "CDS English", "SSB Reasoning"),
            isCompetitiveShortcut = true
        ),
        StudyCategory(
            id = "general_knowledge",
            title = "General Knowledge",
            subtitle = "Static GK, Geography, Science Facts & World Affairs",
            group = StudyCategoryGroup.CORE_SKILLS,
            icon = Icons.Rounded.Public,
            syllabusTopics = listOf("Indian Geography", "World Organizations", "Awards & Books", "Science & Tech")
        ),
        StudyCategory(
            id = "computer",
            title = "Computer",
            subtitle = "Fundamentals, Programming Logic, DBMS & Networking",
            group = StudyCategoryGroup.CORE_SKILLS,
            icon = Icons.Rounded.Computer,
            syllabusTopics = listOf("Computer Fundamentals", "MS Office & Shortcuts", "Networking & Cyber Safety", "Coding Basics")
        ),
        StudyCategory(
            id = "english",
            title = "English",
            subtitle = "Grammar, Vocabulary, Comprehension & Communication",
            group = StudyCategoryGroup.CORE_SKILLS,
            icon = Icons.Rounded.Spellcheck,
            syllabusTopics = listOf("Tenses & Grammar Rules", "Idioms & Vocabulary", "Reading Comprehension", "Writing Skills")
        )
    )

    override fun getCategories(): List<StudyCategory> = categories

    override fun getCategoryById(id: String): StudyCategory? = categories.firstOrNull { it.id == id }

    override fun getCompetitiveShortcuts(): List<StudyCategory> =
        categories.filter { it.isCompetitiveShortcut }
}

class FirestoreStudyCatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : StudyCatalogRepository {

    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    private val localCatalog = DefaultStudyCatalogRepository()
    private val verifiedSeededIds = mutableSetOf<String>()

    override val contentSyncStatus: ServiceStatus
        get() = statusForUser(auth.currentUser != null)

    override fun getCategories(): List<StudyCategory> = localCatalog.getCategories()

    override fun getCategoryById(id: String): StudyCategory? = localCatalog.getCategoryById(id)

    override fun getCompetitiveShortcuts(): List<StudyCategory> = localCatalog.getCompetitiveShortcuts()

    override fun isLiveCurriculumSupported(categoryId: String): Boolean =
        categoryId in SUPPORTED_CATEGORY_IDS

    override fun observeContentSyncStatus(): Flow<ServiceStatus> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(statusForUser(firebaseAuth.currentUser != null))
        }
        trySend(statusForUser(auth.currentUser != null))
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun ensureSeededCurriculumForSupportedTracks(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in before syncing curriculum."))

        return try {
            for (categoryId in SUPPORTED_ORDER) {
                if (categoryId in verifiedSeededIds) continue
                ensureTrackExistsInFirestore(categoryId, uid)
                verifiedSeededIds.add(categoryId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCategoryCurriculum(categoryId: String): Result<CategoryCurriculumContent?> {
        if (!isLiveCurriculumSupported(categoryId)) {
            return Result.success(null)
        }
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to load live Firestore lessons and mock tests."))

        val docRef = db.collection(COLLECTION_CURRICULUM).document(categoryId)
        return try {
            val snapshot = ensureTrackExistsInFirestore(categoryId, uid)
            verifiedSeededIds.add(categoryId)
            Result.success(snapshot.toCategoryCurriculumContent())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun ensureTrackExistsInFirestore(
        categoryId: String,
        uid: String
    ): DocumentSnapshot {
        val docRef = db.collection(COLLECTION_CURRICULUM).document(categoryId)
        val initialSnap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }

        if (initialSnap.exists()) {
            return initialSnap
        }

        val payload = buildSeedPayload(categoryId, uid)
        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fsError = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val raceSnap = docRef.get().await()
                if (raceSnap.exists()) return raceSnap
            }
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }

        return docRef.get().await()
    }

    private fun statusForUser(isSignedIn: Boolean): ServiceStatus {
        return if (isSignedIn) {
            ServiceStatus.Connected
        } else {
            ServiceStatus.PendingConfiguration(
                serviceName = "Live Curriculum Requires Sign-In",
                summary = "Sign in with Google to load and sync live Firestore lessons & mock tests for Class 6–12, UP Board, CBSE, SSC, Railway, and Banking."
            )
        }
    }

    private fun DocumentSnapshot.toCategoryCurriculumContent(): CategoryCurriculumContent {
        val rawLessons = (get("lessons") as? List<*>) ?: emptyList<Any>()
        val lessons = rawLessons.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            StudyLessonItem(
                id = map["id"] as? String ?: "",
                title = map["title"] as? String ?: "",
                summary = map["summary"] as? String ?: "",
                durationMinutes = (map["durationMinutes"] as? Number)?.toInt() ?: 15
            )
        }

        val rawTests = (get("mockTests") as? List<*>) ?: emptyList<Any>()
        val mockTests = rawTests.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            StudyMockTestItem(
                id = map["id"] as? String ?: "",
                title = map["title"] as? String ?: "",
                questionCount = (map["questionCount"] as? Number)?.toInt() ?: 20,
                durationMinutes = (map["durationMinutes"] as? Number)?.toInt() ?: 20,
                difficulty = map["difficulty"] as? String ?: "Standard"
            )
        }

        return CategoryCurriculumContent(
            categoryId = getString("categoryId") ?: id,
            title = getString("title") ?: id,
            lessons = lessons,
            mockTests = mockTests,
            isFromFirestore = true
        )
    }

    private fun buildSeedPayload(categoryId: String, uid: String): Map<String, Any> {
        val seed = seedCatalog[categoryId]
            ?: error("Unsupported seed category: $categoryId")
        return mapOf(
            "categoryId" to seed.categoryId,
            "title" to seed.title,
            "lessons" to seed.lessons.map { lesson ->
                mapOf(
                    "id" to lesson.id,
                    "title" to lesson.title,
                    "summary" to lesson.summary,
                    "durationMinutes" to lesson.durationMinutes
                )
            },
            "mockTests" to seed.mockTests.map { test ->
                mapOf(
                    "id" to test.id,
                    "title" to test.title,
                    "questionCount" to test.questionCount,
                    "durationMinutes" to test.durationMinutes,
                    "difficulty" to test.difficulty
                )
            },
            "seededByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        const val COLLECTION_CURRICULUM = "study_curriculum"
        val SUPPORTED_ORDER = listOf("class_6_12", "up_board", "cbse", "ssc", "railway", "banking")
        val SUPPORTED_CATEGORY_IDS = SUPPORTED_ORDER.toSet()

        private val seedCatalog: Map<String, CategoryCurriculumContent> = mapOf(
            "class_6_12" to CategoryCurriculumContent(
                categoryId = "class_6_12",
                title = "Class 6–12",
                lessons = listOf(
                    StudyLessonItem("c612_l1", "NCERT Algebra & Quadratic Foundations", "Step-by-step derivations and core problem solving.", 25),
                    StudyLessonItem("c612_l2", "Laws of Motion & Optics Revision", "Conceptual diagrams, formulas, and board numericals.", 30),
                    StudyLessonItem("c612_l3", "Organic Chemistry & Periodic Trends", "Reaction mechanisms and key NCERT exceptions.", 25)
                ),
                mockTests = listOf(
                    StudyMockTestItem("c612_m1", "NCERT Science & Maths Benchmark", 30, 35, "Foundation"),
                    StudyMockTestItem("c612_m2", "Senior Secondary Assertion-Reason Drill", 25, 30, "Intermediate")
                )
            ),
            "up_board" to CategoryCurriculumContent(
                categoryId = "up_board",
                title = "UP Board",
                lessons = listOf(
                    StudyLessonItem("up_l1", "UPMSP Class 10 Ganit Pramey & Trikonmiti", "Bilingual theorem proofs and board scoring steps.", 30),
                    StudyLessonItem("up_l2", "Class 12 Bhautik Vigyan Vidyut Chumbakatva", "Gauss law, Biot-Savart derivations, and numericals.", 35),
                    StudyLessonItem("up_l3", "Hindi & English Gadya-Padya Vyakhya", "Important UP Board passages and grammar rules.", 20)
                ),
                mockTests = listOf(
                    StudyMockTestItem("up_m1", "UPMSP Class 10 Model Paper Test", 40, 45, "Board Level"),
                    StudyMockTestItem("up_m2", "UP Board Class 12 PCM/PCB Rapid Quiz", 30, 35, "Standard")
                )
            ),
            "cbse" to CategoryCurriculumContent(
                categoryId = "cbse",
                title = "CBSE",
                lessons = listOf(
                    StudyLessonItem("cbse_l1", "CBSE Competency & Case-Study Workshop", "Source-based and application-focused board questions.", 25),
                    StudyLessonItem("cbse_l2", "NCERT Exemplar Calculus & Vectors", "High-weightage Class 12 problem patterns.", 35),
                    StudyLessonItem("cbse_l3", "Science Blueprint & Formula Capsules", "Quick revision sheets for Physics, Chemistry, Biology.", 20)
                ),
                mockTests = listOf(
                    StudyMockTestItem("cbse_m1", "CBSE Sample Paper Full Pattern Set", 35, 45, "Board Level"),
                    StudyMockTestItem("cbse_m2", "Competency Case-Based Sprint Test", 20, 25, "Standard")
                )
            ),
            "ssc" to CategoryCurriculumContent(
                categoryId = "ssc",
                title = "SSC",
                lessons = listOf(
                    StudyLessonItem("ssc_l1", "Percentage, Ratio & Profit-Loss Shortcuts", "Fast Tier-1 & Tier-2 calculation techniques.", 25),
                    StudyLessonItem("ssc_l2", "Syllogism, Coding & Number Series", "High-accuracy General Intelligence patterns.", 25),
                    StudyLessonItem("ssc_l3", "SSC Cloze Test, Idioms & Error Spotting", "Frequently tested CGL/CHSL grammar rules.", 20)
                ),
                mockTests = listOf(
                    StudyMockTestItem("ssc_m1", "SSC CGL Tier-1 Sectional Quant & Reasoning", 50, 40, "Exam Level"),
                    StudyMockTestItem("ssc_m2", "CHSL General Awareness & English Drill", 50, 30, "Standard")
                )
            ),
            "railway" to CategoryCurriculumContent(
                categoryId = "railway",
                title = "Railway",
                lessons = listOf(
                    StudyLessonItem("rrb_l1", "RRB Speed, Time, Distance & Trains", "PYQ-aligned arithmetic methods for NTPC & ALP.", 25),
                    StudyLessonItem("rrb_l2", "RRB General Science: Physics & Biology", "NCERT-based static science high-yield notes.", 30),
                    StudyLessonItem("rrb_l3", "Venn Diagrams, Analogy & Seating Basics", "Structured CBT-1 reasoning walkthroughs.", 20)
                ),
                mockTests = listOf(
                    StudyMockTestItem("rrb_m1", "RRB NTPC CBT-1 Mini Mock", 40, 35, "Exam Level"),
                    StudyMockTestItem("rrb_m2", "Railway Group D General Science Test", 30, 25, "Standard")
                )
            ),
            "banking" to CategoryCurriculumContent(
                categoryId = "banking",
                title = "Banking",
                lessons = listOf(
                    StudyLessonItem("bank_l1", "Bar, Pie & Caselet Data Interpretation", "Approximation and multi-graph speed drills.", 30),
                    StudyLessonItem("bank_l2", "Floor, Box & Circular Seating Puzzles", "Variable-based Mains puzzle elimination rules.", 35),
                    StudyLessonItem("bank_l3", "RBI Monetary Policy & Banking Awareness", "Repo, CRR, SLR, NPAs, and current financial terms.", 20)
                ),
                mockTests = listOf(
                    StudyMockTestItem("bank_m1", "IBPS PO Prelims Speed Test", 35, 20, "Exam Level"),
                    StudyMockTestItem("bank_m2", "SBI Clerk Puzzles & DI Sectional Quiz", 30, 20, "Intermediate")
                )
            )
        )
    }
}

