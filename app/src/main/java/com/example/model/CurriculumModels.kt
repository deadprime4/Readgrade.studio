package com.example.model

data class TextbookQuestion(
    val numberLabel: String,
    val questionText: String,
    val answerText: String,
    val isVerified: Boolean,
)

data class TextbookExercise(
    val heading: String,
    val questions: List<TextbookQuestion>,
    val isVerifiedBundled: Boolean = true,
)

data class TextbookChapter(
    val number: Int,
    val title: String,
    val keyTopics: List<String>,
    val exercises: List<TextbookExercise> = emptyList(),
)

data class SubjectCatalogEntry(
    val name: String,
    val textbookTitle: String,
    val chapters: List<TextbookChapter>,
)

object CurriculumCatalog {

    val class10Subjects = listOf(
        "Kannada", "English", "Hindi", "Sanskrit", "Mathematics", "Science", "Social Science"
    )

    val pucScienceSubjects = listOf(
        "Physics", "Chemistry", "Mathematics", "Biology", "Computer Science"
    )

    val pucCommerceSubjects = listOf(
        "Accountancy", "Business Studies", "Economics", "Statistics"
    )

    val pucArtsSubjects = listOf(
        "History", "Political Science", "Economics", "Sociology", "Psychology"
    )

    fun availableSubjects(level: AcademicLevel, stream: PucStream): List<String> =
        when (level) {
            AcademicLevel.CLASS_10 -> class10Subjects
            AcademicLevel.FIRST_PUC, AcademicLevel.SECOND_PUC -> when (stream) {
                PucStream.SCIENCE -> pucScienceSubjects
                PucStream.COMMERCE -> pucCommerceSubjects
                PucStream.ARTS -> pucArtsSubjects
                PucStream.NONE -> pucScienceSubjects
            }
        }

    fun chaptersFor(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
    ): List<TextbookChapter> {
        val key = "${level.name}::$subject"
        return chapterBank[key] ?: defaultChaptersFor(board, level, subject)
    }

    fun textbookTitleFor(board: EducationBoard, level: AcademicLevel, subject: String): String {
        val prefix = when (board) {
            EducationBoard.KARNATAKA -> if (level == AcademicLevel.CLASS_10) "KTBS" else "DPUE Karnataka"
            EducationBoard.CBSE -> "CBSE"
            EducationBoard.NCERT -> "NCERT"
        }
        return "$prefix ${level.displayName} $subject"
    }

    private fun defaultChaptersFor(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
    ): List<TextbookChapter> = listOf(
        TextbookChapter(
            number = 1,
            title = "$subject Fundamentals (${board.shortName})",
            keyTopics = listOf("Core Definitions", "Conceptual Laws", "Worked Examples")
        ),
        TextbookChapter(
            number = 2,
            title = "Core Principles & Applications",
            keyTopics = listOf("Derivations", "Problem Solving", "Board Exam Patterns")
        ),
        TextbookChapter(
            number = 3,
            title = "Analytical & Revision Problems",
            keyTopics = listOf("Case Studies", "Numerical Drills", "Previous Year Questions")
        ),
    )

    private val chapterBank: Map<String, List<TextbookChapter>> = mapOf(
        "CLASS_10::Mathematics" to listOf(
            TextbookChapter(
                1, "Arithmetic Progressions",
                listOf("nth Term of an AP", "Sum of First n Terms", "Common Difference"),
                listOf(
                    TextbookExercise(
                        heading = "Exercise 1.1",
                        questions = listOf(
                            TextbookQuestion(
                                "1(i)",
                                "Find the 10th term of the AP: 2, 7, 12, ...",
                                "Here a = 2, d = 7 - 2 = 5, n = 10.\naₙ = a + (n - 1)d = 2 + (10 - 1)5 = 2 + 45 = 47.",
                                isVerified = true
                            ),
                            TextbookQuestion(
                                "2",
                                "Find the sum of first 22 terms of the AP: 8, 3, -2, ...",
                                "Here a = 8, d = 3 - 8 = -5, n = 22.\nSₙ = (n/2)[2a + (n - 1)d] = 11[16 + 21(-5)] = 11[16 - 105] = 11(-89) = -979.",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "Triangles", listOf("Basic Proportionality Theorem", "Similarity Criteria", "Pythagoras Theorem")),
            TextbookChapter(3, "Quadratic Equations", listOf("Factorisation", "Quadratic Formula", "Nature of Roots")),
            TextbookChapter(4, "Introduction to Trigonometry", listOf("Trigonometric Ratios", "Standard Angles", "Identities")),
        ),
        "CLASS_10::Science" to listOf(
            TextbookChapter(
                1, "Chemical Reactions and Equations",
                listOf("Balancing Equations", "Combination & Decomposition", "Oxidation & Reduction"),
                listOf(
                    TextbookExercise(
                        heading = "In-Text & End Exercise",
                        questions = listOf(
                            TextbookQuestion(
                                "1",
                                "Why should a magnesium ribbon be cleaned before burning in air?",
                                "Magnesium reacts with atmospheric oxygen and moisture to form a protective layer of basic magnesium oxide/carbonate on its surface. Cleaning with sandpaper removes this layer so the ribbon burns readily in air.",
                                isVerified = true
                            ),
                            TextbookQuestion(
                                "2",
                                "Write the balanced equation for: Hydrogen + Chlorine → Hydrogen chloride",
                                "H₂(g) + Cl₂(g) → 2HCl(g)",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "Acids, Bases and Salts", listOf("pH Scale", "Neutralisation", "Chlor-alkali Process")),
            TextbookChapter(3, "Life Processes", listOf("Nutrition", "Respiration", "Transportation", "Excretion")),
            TextbookChapter(4, "Electricity", listOf("Ohm's Law", "Resistance in Series & Parallel", "Joule's Law")),
        ),
        "CLASS_10::Sanskrit" to listOf(
            TextbookChapter(
                1, "प्रथमः पाठः — सुभाषितानि",
                listOf("श्लोकान्वयः", "सन्धिविच्छेदः", "पदपरिचयः"),
                listOf(
                    TextbookExercise(
                        heading = "अभ्यासः",
                        questions = emptyList(),
                        isVerifiedBundled = true
                    ),
                    TextbookExercise(
                        heading = "एकवाक्येन उत्तरं लिखत",
                        questions = listOf(
                            TextbookQuestion(
                                "१.",
                                "पृथिव्यां त्रीणि रत्नानि कानि?",
                                "पृथिव्यां जलम्, अन्नम्, सुभाषितं च त्रीणि रत्नानि सन्ति।",
                                isVerified = true
                            ),
                            TextbookQuestion(
                                "२.",
                                "मूढैः कुत्र रत्नसंज्ञा विधीयते?",
                                "मूढैः पाषाणखण्डेषु रत्नसंज्ञा विधीयते।",
                                isVerified = true
                            )
                        )
                    ),
                    TextbookExercise(
                        heading = "पूर्णवाक्येन उत्तरं लिखत",
                        questions = listOf(
                            TextbookQuestion(
                                "१.",
                                "पृथिवी केन धार्यते?",
                                "पृथिवी सत्येन धार्यते।",
                                isVerified = true
                            )
                        )
                    ),
                    TextbookExercise(
                        heading = "रिक्तस्थानानि पूरयत",
                        questions = listOf(
                            TextbookQuestion(
                                "१.",
                                "सत्येन ______ रविः। (तपति / वाति)",
                                "तपति — सत्येन तपति रविः।",
                                isVerified = true
                            )
                        )
                    ),
                    TextbookExercise(
                        heading = "सन्धिं कुरुत",
                        questions = listOf(
                            TextbookQuestion(
                                "१.",
                                "सु + भाषितम् = ______",
                                "सुभाषितम्",
                                isVerified = true
                            ),
                            TextbookQuestion(
                                "२.",
                                "सत् + जनः = ______",
                                "सज्जनः (श्चुत्व-जश्त्व सन्धिः)",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "द्वितीयः पाठः — बुद्धिर्बलवती सदा", listOf("कथासारः", "समासः", "पर्यायपदानि")),
        ),
        "CLASS_10::Kannada" to listOf(
            TextbookChapter(
                1, "ಗದ್ಯ ೧ — ಯುದ್ಧ",
                listOf("ಪದಗಳ ಅರ್ಥ", "ಸಂದರ್ಭ ಸೂಚಿಸಿ ವಿವರಿಸಿ", "ವ್ಯಾಕರಣ"),
                listOf(
                    TextbookExercise(
                        heading = "ಒಂದು ವಾಕ್ಯದಲ್ಲಿ ಉತ್ತರಿಸಿ",
                        questions = listOf(
                            TextbookQuestion(
                                "೧.",
                                "ರಾಹಿಲನು ಎಲ್ಲಿಗೆ ಹೊರಟಿದ್ದನು?",
                                "ರಾಹಿಲನು ಯುದ್ಧಭೂಮಿಯತ್ತ ಗಾಯಗೊಂಡ ಸೈನಿಕರಿಗೆ ಸಹಾಯ ಮಾಡಲು ಹೊರಟಿದ್ದನು.",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "ಪದ್ಯ ೧ — ಸಂಕಲ್ಪ ಗೀತೆ", listOf("ಕವಿ ಪರಿಚಯ", "ಭಾವಾರ್ಥ", "ಪ್ರಾಸ ಪದಗಳು")),
        ),
        "CLASS_10::Hindi" to listOf(
            TextbookChapter(
                1, "कबीर — साखी",
                listOf("दोहा भावार्थ", "शब्दार्थ", "काव्य सौंदर्य"),
                listOf(
                    TextbookExercise(
                        heading = "प्रश्न-अभ्यास",
                        questions = listOf(
                            TextbookQuestion(
                                "1.",
                                "मीठी वाणी बोलने से औरों को सुख और अपने तन को शीतलता कैसे प्राप्त होती है?",
                                "मीठी वाणी बोलने से मन का अहंकार मिटता है, सुनने वाले को प्रसन्नता मिलती है तथा स्वयं के मन और तन को भी शांति एवं शीतलता का अनुभव होता है।",
                                isVerified = true
                            )
                        )
                    )
                )
            )
        ),
        "CLASS_10::English" to listOf(
            TextbookChapter(1, "A Letter to God", listOf("Plot Summary", "Character Sketch of Lencho", "Irony")),
            TextbookChapter(2, "Nelson Mandela: Long Walk to Freedom", listOf("Apartheid Struggle", "Twin Obligations", "Comprehension")),
        ),
        "CLASS_10::Social Science" to listOf(
            TextbookChapter(1, "The Rise of Nationalism in Europe", listOf("French Revolution", "Unification of Germany & Italy", "Treaty of Vienna")),
            TextbookChapter(2, "Resources and Development", listOf("Resource Planning", "Land Degradation", "Soil Classification")),
        ),
        "FIRST_PUC::Physics" to listOf(
            TextbookChapter(
                1, "Units and Measurements",
                listOf("SI Units", "Dimensional Analysis", "Significant Figures"),
                listOf(
                    TextbookExercise(
                        heading = "NCERT / PU Exercise",
                        questions = listOf(
                            TextbookQuestion(
                                "1.1",
                                "Fill in the blanks: The volume of a cube of side 1 cm is equal to ___ m³.",
                                "1 cm = 10⁻² m. Volume = (10⁻² m)³ = 10⁻⁶ m³.",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "Motion in a Straight Line", listOf("Kinematic Equations", "v-t Graphs", "Relative Velocity")),
            TextbookChapter(3, "Laws of Motion", listOf("Newton's Laws", "Conservation of Momentum", "Friction")),
        ),
        "SECOND_PUC::Physics" to listOf(
            TextbookChapter(
                1, "Electric Charges and Fields",
                listOf("Coulomb's Law", "Electric Field Lines", "Gauss's Law"),
                listOf(
                    TextbookExercise(
                        heading = "Board & NCERT Exercise",
                        questions = listOf(
                            TextbookQuestion(
                                "1.1",
                                "What is the force between two small charged spheres having charges of 2 × 10⁻⁷ C and 3 × 10⁻⁷ C placed 30 cm apart in air?",
                                "Given q₁ = 2×10⁻⁷ C, q₂ = 3×10⁻⁷ C, r = 0.30 m.\nF = (9×10⁹ × 2×10⁻⁷ × 3×10⁻⁷) / (0.30)² = 5.4×10⁻⁴ / 0.09 = 6 × 10⁻³ N (repulsive).",
                                isVerified = true
                            )
                        )
                    )
                )
            ),
            TextbookChapter(2, "Electrostatic Potential and Capacitance", listOf("Equipotential Surfaces", "Parallel Plate Capacitor", "Dielectrics")),
            TextbookChapter(3, "Current Electricity", listOf("Ohm's Law", "Kirchhoff's Rules", "Wheatstone Bridge")),
            TextbookChapter(4, "Electromagnetic Induction", listOf("Faraday's Law", "Lenz's Law", "Self & Mutual Inductance")),
        ),
        "SECOND_PUC::Chemistry" to listOf(
            TextbookChapter(1, "Solutions", listOf("Raoult's Law", "Colligative Properties", "Van't Hoff Factor")),
            TextbookChapter(2, "Electrochemistry", listOf("Nernst Equation", "Conductance", "Fuel Cells")),
            TextbookChapter(3, "Chemical Kinetics", listOf("Rate Law", "Order & Molecularity", "Arrhenius Equation")),
        ),
        "SECOND_PUC::Mathematics" to listOf(
            TextbookChapter(1, "Relations and Functions", listOf("Equivalence Relations", "Bijective Functions", "Composition")),
            TextbookChapter(2, "Matrices and Determinants", listOf("Matrix Multiplication", "Adjoint & Inverse", "Cramer's / Matrix Method")),
            TextbookChapter(3, "Continuity and Differentiability", listOf("Chain Rule", "Logarithmic Differentiation", "Mean Value Theorem")),
        ),
    )
}
