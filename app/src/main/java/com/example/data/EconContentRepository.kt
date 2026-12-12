package com.example.data

import android.content.Context
import com.example.model.EssayPrompt
import com.example.model.Flashcard
import com.example.model.McqQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class EconContentRepository(private val context: Context) {

    @Volatile
    private var cachedMcqs: List<McqQuestion>? = null

    private data class McqBnOverlay(
        val chapterBn: String,
        val difficultyBn: String,
        val questionBn: String,
        val optionsBn: List<String>,
        val explanationBn: String
    )

    suspend fun loadAllMcqs(): List<McqQuestion> = withContext(Dispatchers.IO) {
        cachedMcqs?.let { return@withContext it }

        val bnFiles = listOf(
            "paper1_mcqs_1_bn.json",
            "paper1_mcqs_2_bn.json",
            "paper2_mcqs_1_bn.json",
            "paper2_mcqs_2_bn.json"
        )
        val bnMap = HashMap<String, McqBnOverlay>(500)
        for (fileName in bnFiles) {
            runCatching {
                val raw = context.assets.open(fileName).bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(raw)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val optsJson = obj.getJSONArray("optionsBn")
                    val opts = (0 until optsJson.length()).map { idx -> optsJson.getString(idx) }
                    bnMap[obj.getString("id")] = McqBnOverlay(
                        chapterBn = obj.getString("chapterBn"),
                        difficultyBn = obj.getString("difficultyBn"),
                        questionBn = obj.getString("questionBn"),
                        optionsBn = opts,
                        explanationBn = obj.getString("explanationBn")
                    )
                }
            }
        }

        val files = listOf(
            "paper1_mcqs_1.json",
            "paper1_mcqs_2.json",
            "paper2_mcqs_1.json",
            "paper2_mcqs_2.json"
        )

        val result = ArrayList<McqQuestion>(500)
        for (fileName in files) {
            val raw = context.assets.open(fileName).bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                val optionsJson = obj.getJSONArray("options")
                val options = (0 until optionsJson.length()).map { idx ->
                    optionsJson.getString(idx)
                }
                val bn = bnMap[id]
                result.add(
                    McqQuestion(
                        id = id,
                        paper = obj.getInt("paper"),
                        chapter = obj.getString("chapter"),
                        difficulty = obj.getString("difficulty"),
                        question = obj.getString("question"),
                        options = options,
                        correctIndex = obj.getInt("correctIndex"),
                        explanation = obj.getString("explanation"),
                        chapterBn = bn?.chapterBn,
                        difficultyBn = bn?.difficultyBn,
                        questionBn = bn?.questionBn,
                        optionsBn = bn?.optionsBn,
                        explanationBn = bn?.explanationBn
                    )
                )
            }
        }
        cachedMcqs = result
        result
    }

    fun getCuratedFlashcards(): List<Flashcard> = curatedFlashcards.map { card ->
        val bn = EconBanglaCatalog.flashcardTranslations[card.id]
        if (bn != null) {
            card.copy(
                chapterBn = bn.chapterBn,
                termBn = bn.termBn,
                definitionBn = bn.definitionBn,
                diagramCueBn = bn.diagramCueBn,
                examTipBn = bn.examTipBn
            )
        } else {
            card
        }
    }

    fun getEssayPrompts(): List<EssayPrompt> = curatedEssayPrompts.map { prompt ->
        val bn = EconBanglaCatalog.essayTranslations[prompt.id]
        if (bn != null) {
            prompt.copy(
                chapterBn = bn.chapterBn,
                titleBn = bn.titleBn,
                stimulusBn = bn.stimulusBn,
                rubricChecklistBn = bn.rubricChecklistBn,
                modelOutlineBn = bn.modelOutlineBn
            )
        } else {
            prompt
        }
    }

    companion object {
        private val curatedFlashcards = listOf(
            // Paper 1: Microeconomics
            Flashcard(
                id = "fc_p1_01",
                paper = 1,
                chapter = "Basic Economic Problem",
                term = "Production Possibility Frontier (PPF)",
                definition = "A curve showing maximum attainable combinations of two goods an economy can produce with fixed resources and technology at full efficiency.",
                diagramCue = "Concave outward-bowed curve; points inside = unemployment/inefficiency; outward shift = tech or resource growth.",
                examTip = "Always explain why a bowed PPF reflects increasing marginal opportunity cost due to imperfect factor substitutability."
            ),
            Flashcard(
                id = "fc_p1_02",
                paper = 1,
                chapter = "Basic Economic Problem",
                term = "Opportunity Cost",
                definition = "The value of the next best alternative foregone when making a choice under scarcity.",
                diagramCue = "Measured by the negative slope (-dY/dX) of the PPF between two production points.",
                examTip = "Distinguish explicit cash outlays from implicit foregone alternatives like time or self-owned capital."
            ),
            Flashcard(
                id = "fc_p1_03",
                paper = 1,
                chapter = "Utility & Demand",
                term = "Law of Diminishing Marginal Utility",
                definition = "Holding other factors constant, each successive unit of a good consumed within a period yields smaller additional satisfaction.",
                diagramCue = "MU slopes downward and crosses zero at the exact quantity where Total Utility (TU) peaks.",
                examTip = "Link diminishing MU directly to why demand curves slope downward and why diamond-water paradox holds."
            ),
            Flashcard(
                id = "fc_p1_04",
                paper = 1,
                chapter = "Utility & Demand",
                term = "Indifference Curve & Consumer Equilibrium",
                definition = "An indifference curve maps bundles giving equal utility. Equilibrium occurs where the budget line is tangent to the highest reachable indifference curve.",
                diagramCue = "Convex curve tangent to straight budget line: MRSxy = Px / Py.",
                examTip = "Mention completeness, transitivity, and diminishing MRS when explaining why indifference curves cannot intersect."
            ),
            Flashcard(
                id = "fc_p1_05",
                paper = 1,
                chapter = "Utility & Demand",
                term = "Giffen Good vs. Normal Good",
                definition = "A Giffen good is a strongly inferior staple whose negative income effect outweighs the substitution effect when price rises, creating an upward-sloping demand curve.",
                diagramCue = "Price rise -> positive total Qd change (income effect > substitution effect).",
                examTip = "Every Giffen good is inferior, but not every inferior good is a Giffen good."
            ),
            Flashcard(
                id = "fc_p1_06",
                paper = 1,
                chapter = "Supply, Equilibrium & Elasticity",
                term = "Price Elasticity of Demand (PED) & Revenue",
                definition = "PED measures % change in quantity demanded divided by % change in price. When |PED| > 1, cutting price increases total revenue.",
                diagramCue = "Midpoint of a linear demand curve has |PED| = 1 and MR = 0, maximizing TR.",
                examTip = "Quote real-world determinants: close substitutes, budget share, necessity vs luxury, and time horizon."
            ),
            Flashcard(
                id = "fc_p1_07",
                paper = 1,
                chapter = "Supply, Equilibrium & Elasticity",
                term = "Tax Incidence & Elasticity",
                definition = "The economic burden of an indirect tax falls more heavily on whichever side of the market (buyers or sellers) is more price inelastic.",
                diagramCue = "Upward supply shift by tax t; steeper curve absorbs larger vertical price wedge.",
                examTip = "Note that legal liability to remit tax does not determine final economic incidence."
            ),
            Flashcard(
                id = "fc_p1_08",
                paper = 1,
                chapter = "Supply, Equilibrium & Elasticity",
                term = "Price Ceiling vs. Price Floor",
                definition = "A binding price ceiling (below equilibrium) causes chronic shortages; a binding price floor (above equilibrium) generates surpluses.",
                diagramCue = "Draw horizontal line below Pe (Qd > Qs shortage) or above Pe (Qs > Qd surplus).",
                examTip = "Evaluate unintended effects in HSC essays: black markets for ceilings, storage costs for agricultural floors."
            ),
            Flashcard(
                id = "fc_p1_09",
                paper = 1,
                chapter = "Production & Returns",
                term = "Law of Variable Proportions (Short Run)",
                definition = "Adding variable labor to fixed capital eventually causes Marginal Product to decline (Stage II rational zone) and even turn negative (Stage III).",
                diagramCue = "MP intersects AP from above at AP's peak; TP peaks where MP = 0.",
                examTip = "Clearly separate short-run diminishing returns (one fixed factor) from long-run returns to scale (all inputs vary)."
            ),
            Flashcard(
                id = "fc_p1_10",
                paper = 1,
                chapter = "Production & Returns",
                term = "Isoquant & MRTS",
                definition = "An isoquant shows input combinations (L, K) yielding identical output. Cost minimization occurs at tangency with the isocost line: MPL/w = MPK/r.",
                diagramCue = "Convex isoquant tangent to straight isocost line C = wL + rK.",
                examTip = "Compare MRTS = MPL/MPK directly with the slope of the isocost line w/r."
            ),
            Flashcard(
                id = "fc_p1_11",
                paper = 1,
                chapter = "Costs & Revenue",
                term = "MC, ATC, and AVC Geometry",
                definition = "Marginal Cost intersects both Average Variable Cost and Average Total Cost from below at their respective minimum points.",
                diagramCue = "ATC and AVC converge vertically as output grows because AFC = TFC/Q shrinks continuously.",
                examTip = "Explain the short-run shutdown rule: stay open if P >= AVC even while incurring economic loss (P < ATC)."
            ),
            Flashcard(
                id = "fc_p1_12",
                paper = 1,
                chapter = "Costs & Revenue",
                term = "Long-Run Average Cost (LRAC) & MES",
                definition = "LRAC is the lower envelope of short-run AC curves. Economies of scale pull LRAC down until Minimum Efficient Scale (MES); diseconomies push it up.",
                diagramCue = "Boat-shaped LRAC tangent to multiple U-shaped SRAC curves.",
                examTip = "Contrast internal economies (bulk buying, finance, technical) with external cluster economies."
            ),
            Flashcard(
                id = "fc_p1_13",
                paper = 1,
                chapter = "Market Structures",
                term = "Perfect Competition Long-Run Equilibrium",
                definition = "Free entry eliminates supernormal profit so firms earn normal profit at P = MR = MC = min LRAC, achieving both productive and allocative efficiency.",
                diagramCue = "Horizontal demand (AR=MR) tangent to bottom of ATC curve.",
                examTip = "State clearly why P = MC means allocative efficiency and P = min ATC means productive efficiency."
            ),
            Flashcard(
                id = "fc_p1_14",
                paper = 1,
                chapter = "Market Structures",
                term = "Monopoly & Deadweight Welfare Loss",
                definition = "A profit-maximizing monopolist equates MR = MC and charges P > MC along a downward demand curve, restricting output and creating deadweight loss.",
                diagramCue = "MR has twice the slope of AR; shaded welfare triangle lies between Qm and Qc.",
                examTip = "Balance static deadweight loss against Schumpeterian dynamic efficiency and natural monopoly scale."
            ),
            Flashcard(
                id = "fc_p1_15",
                paper = 1,
                chapter = "Market Structures",
                term = "Oligopoly & Kinked Demand Curve",
                definition = "Firms face an elastic upper demand segment (rivals ignore price hikes) and an inelastic lower segment (rivals match price cuts), producing sticky prices.",
                diagramCue = "Kink at current P*, Q* creates a vertical discontinuity gap in the MR curve.",
                examTip = "Pair Sweezy's kinked model with Prisoner's Dilemma to explain why cartels tend to cheat."
            ),
            Flashcard(
                id = "fc_p1_16",
                paper = 1,
                chapter = "Factor Markets & Market Failure",
                term = "Ricardian Rent vs. Transfer Earnings",
                definition = "Transfer earnings is the minimum pay needed to retain a factor in its current use; economic rent is any surplus earned above transfer earnings.",
                diagramCue = "Perfectly inelastic land supply -> 100% of payment is pure economic rent.",
                examTip = "Use this concept to explain why top surgeons or athletes earn huge economic rents."
            ),
            Flashcard(
                id = "fc_p1_17",
                paper = 1,
                chapter = "Factor Markets & Market Failure",
                term = "Externalities & Pigouvian Taxes",
                definition = "Negative production externalities cause MSC > MPC and overproduction; a Pigouvian tax equal to Marginal External Cost restores the social optimum (MSB = MSC).",
                diagramCue = "MPC shifts upward to MSC; deadweight welfare triangle points toward Q_opt.",
                examTip = "Compare Pigouvian taxes with cap-and-trade permits and Coase bargaining."
            ),
            Flashcard(
                id = "fc_p1_18",
                paper = 1,
                chapter = "Factor Markets & Market Failure",
                term = "Public Goods & Free-Rider Problem",
                definition = "Pure public goods are non-rival and non-excludable (e.g., street lights, flood levees), causing private markets to fail via free riding.",
                diagramCue = "Vertical summation of individual marginal willingness-to-pay curves gives MSB.",
                examTip = "Contrast pure public goods with common-pool resources (rival, non-excludable) that suffer the tragedy of the commons."
            ),

            // Paper 2: Macroeconomics & Development
            Flashcard(
                id = "fc_p2_01",
                paper = 2,
                chapter = "National Income & GDP",
                term = "GDP vs. GNI (GNP) & Remittances",
                definition = "GDP measures final domestic output within borders; GNI = GDP + Net Factor Income from Abroad (including expatriate worker remittances/earnings).",
                diagramCue = "GDP = C + I + G + (X - M); avoid double-counting intermediate goods via value added.",
                examTip = "In Bangladesh/HSC Paper 2 essays, highlight how remittances boost GNI and foreign reserves even though they are produced abroad."
            ),
            Flashcard(
                id = "fc_p2_02",
                paper = 2,
                chapter = "National Income & GDP",
                term = "Circular Flow: Leakages & Injections",
                definition = "Savings (S), Taxes (T), and Imports (M) leak out of domestic spending; Investment (I), Government spending (G), and Exports (X) inject demand back in.",
                diagramCue = "Equilibrium occurs where S + T + M = I + G + X.",
                examTip = "Use the circular flow to explain the Paradox of Thrift and fiscal/export multipliers."
            ),
            Flashcard(
                id = "fc_p2_03",
                paper = 2,
                chapter = "National Income & GDP",
                term = "Keynesian Spending Multiplier",
                definition = "An initial autonomous spending injection generates a larger cumulative change in national income: k = 1 / (1 - MPC) in a simple closed economy.",
                diagramCue = "45-degree Keynesian cross diagram: upward shift of AE = C + I + G raises Ye by k * deltaAE.",
                examTip = "Remember open-economy leakages (taxes and imports) reduce the real-world multiplier: k = 1 / (s + t + m)."
            ),
            Flashcard(
                id = "fc_p2_04",
                paper = 2,
                chapter = "Money, Banking & Monetary Policy",
                term = "Credit Creation & Money Multiplier",
                definition = "Commercial banks expand broad money by lending excess deposits repeatedly; theoretical maximum multiplier is 1 / Cash Reserve Ratio (CRR).",
                diagramCue = "Initial deposit D -> Loans (1-r)D -> Subsequent rounds converging to D / r.",
                examTip = "Explain why cash leakages, excess reserves, and non-performing loans dampen real deposit multiplication."
            ),
            Flashcard(
                id = "fc_p2_05",
                paper = 2,
                chapter = "Money, Banking & Monetary Policy",
                term = "Central Bank Monetary Instruments",
                definition = "Quantitative tools (Policy Repo Rate, Open Market Operations, CRR/SLR) regulate total liquidity; qualitative tools (moral suasion, sector caps) direct credit quality.",
                diagramCue = "OMO bond sale -> Money Supply shifts left -> Interest rate rises -> AD shifts left.",
                examTip = "Discuss the liquidity trap and transmission lags when evaluating monetary policy limits."
            ),
            Flashcard(
                id = "fc_p2_06",
                paper = 2,
                chapter = "Money, Banking & Monetary Policy",
                term = "Fisher Equation of Exchange (MV = PT)",
                definition = "Relates money supply (M) and velocity (V) to price level (P) and real transactions (T). Classical monetarists argue stable V and T mean excessive M drives inflation.",
                diagramCue = "Vertical LRAS: shifting AD rightward via money growth raises P without lifting real Y.",
                examTip = "Contrast Fisher's transaction view with Keynes's Liquidity Preference (speculative demand & interest rates)."
            ),
            Flashcard(
                id = "fc_p2_07",
                paper = 2,
                chapter = "Inflation & Unemployment",
                term = "Demand-Pull vs. Cost-Push Inflation",
                definition = "Demand-pull arises from excess AD near full capacity; cost-push arises from rising input/energy/wage costs shifting SRAS left, risking stagflation.",
                diagramCue = "AD right -> P up, Y up; SRAS left -> P up, Y down (stagflation).",
                examTip = "Rate hikes fight demand-pull inflation well, but supply-side reforms are needed for cost-push inflation."
            ),
            Flashcard(
                id = "fc_p2_08",
                paper = 2,
                chapter = "Inflation & Unemployment",
                term = "Short-Run vs. Long-Run Phillips Curve",
                definition = "SRPC shows a short-run trade-off between inflation and unemployment; LRPC is vertical at the Natural Rate of Unemployment (NAIRU) once expectations adjust.",
                diagramCue = "Vertical LRPC intersected by shifting downward-sloping SRPCs.",
                examTip = "Explain Milton Friedman's expectations-augmented insight for full HSC evaluation marks."
            ),
            Flashcard(
                id = "fc_p2_09",
                paper = 2,
                chapter = "Inflation & Unemployment",
                term = "Disguised & Structural Unemployment",
                definition = "Disguised unemployment occurs when surplus rural workers have zero marginal product; structural unemployment stems from skill/geographic mismatches.",
                diagramCue = "TP stays flat as extra farm labor joins (MPL = 0).",
                examTip = "Prescribe TVET vocational training and rural SMEs rather than mere monetary stimulus."
            ),
            Flashcard(
                id = "fc_p2_10",
                paper = 2,
                chapter = "Fiscal Policy & Budget",
                term = "Crowding Out & Deficit Financing",
                definition = "Heavy government borrowing from domestic banks competes for loanable funds, pushing up interest rates and crowding out private investment.",
                diagramCue = "Loanable funds demand shifts right -> real interest rate r rises -> private I falls.",
                examTip = "Distinguish productive capital/ADP deficits (which crowd IN private industry via roads/power) from unproductive deficits."
            ),
            Flashcard(
                id = "fc_p2_11",
                paper = 2,
                chapter = "Fiscal Policy & Budget",
                term = "Direct vs. Indirect Taxes & Laffer Curve",
                definition = "Direct taxes (income/corporate) cannot be easily shifted and support equity; indirect taxes (VAT/customs) are easy to collect but often regressive.",
                diagramCue = "Inverted-U Laffer curve peaking at optimal tax rate t*.",
                examTip = "Highlight expanding the direct tax net and digitizing VAT compliance to lift low tax-to-GDP ratios."
            ),
            Flashcard(
                id = "fc_p2_12",
                paper = 2,
                chapter = "International Trade & BoP",
                term = "Comparative Advantage (Ricardo)",
                definition = "Nations gain mutually from trade by specializing in goods where they have the lowest domestic opportunity cost, even without absolute advantage.",
                diagramCue = "Two straight-line PPFs with different slopes; trading inside the slope bounds expands consumption beyond domestic PPF.",
                examTip = "Acknowledge real-world assumptions: transport costs, diminishing returns, and infant industry dynamics."
            ),
            Flashcard(
                id = "fc_p2_13",
                paper = 2,
                chapter = "International Trade & BoP",
                term = "Marshall-Lerner Condition & J-Curve",
                definition = "Currency depreciation improves the trade balance if |PEDx| + |PEDm| > 1; initially the balance worsens (J-curve) before volumes adjust.",
                diagramCue = "J-shaped curve dipping below zero after depreciation before rising above baseline.",
                examTip = "Always mention import price inelasticity for essential fuel/machinery in developing economies."
            ),
            Flashcard(
                id = "fc_p2_14",
                paper = 2,
                chapter = "International Trade & BoP",
                term = "Balance of Payments: Current vs. Financial Account",
                definition = "Current Account tracks trade in goods/services, primary income, and remittances; Financial Account tracks FDI, portfolio flows, and loans.",
                diagramCue = "Current + Capital + Financial + Reserve Changes = 0.",
                examTip = "Explain why formal remittance channels and export diversification stabilize foreign exchange reserves."
            ),
            Flashcard(
                id = "fc_p2_15",
                paper = 2,
                chapter = "Agriculture, Industry & Growth",
                term = "Harrod-Domar vs. Solow Growth Model",
                definition = "Harrod-Domar links GDP growth to savings rate divided by capital-output ratio (g = s/v); Solow proves long-run per-worker growth depends on TFP innovation.",
                diagramCue = "Solow diagram: s*f(k) intersects (n + d)*k at steady state.",
                examTip = "Use Solow to explain why developing countries need R&D and human capital to avoid the Middle-Income Trap."
            ),
            Flashcard(
                id = "fc_p2_16",
                paper = 2,
                chapter = "Agriculture, Industry & Growth",
                term = "Backward Linkages & Agro-Processing",
                definition = "Backward linkages develop domestic suppliers (spinning, dyeing, packaging) for export industries like RMG, lifting domestic value addition.",
                diagramCue = "Farm/Raw -> Local Processing/Spinning -> Finished Export Value Chain.",
                examTip = "Connect cold-chain storage and SME credit to cutting post-harvest farm losses."
            ),
            Flashcard(
                id = "fc_p2_17",
                paper = 2,
                chapter = "Human Capital, Poverty & Sustainability",
                term = "Lorenz Curve & Gini Coefficient",
                definition = "The Lorenz curve plots cumulative income share against cumulative population share; Gini = Area A / (Area A + B), ranging from 0 (equality) to 1.",
                diagramCue = "Bow beneath the 45-degree line of perfect equality.",
                examTip = "Note that rapid GDP growth can coexist with a rising Gini unless paired with progressive taxes and quality schooling."
            ),
            Flashcard(
                id = "fc_p2_18",
                paper = 2,
                chapter = "Human Capital, Poverty & Sustainability",
                term = "HDI, Capability Approach & Demographic Dividend",
                definition = "HDI measures longevity, schooling, and PPP income; Sen's capabilities emphasize freedoms, while demographic dividend requires educating youth for productive jobs.",
                diagramCue = "Youth bulge entering working age (low dependency ratio) -> higher saving + GDP if employed.",
                examTip = "Emphasize TVET, female workforce participation, and climate resilience for sustainable HSC policy conclusions."
            )
        )

        private val curatedEssayPrompts = listOf(
            // Paper 1 Essays
            EssayPrompt(
                id = "essay_p1_01",
                paper = 1,
                chapter = "Supply, Equilibrium & Elasticity",
                title = "Evaluate the economic impact of a government price ceiling on staple food or urban housing markets.",
                marks = 10,
                stimulus = "To protect low-income urban families from rising living costs, a city authority proposes capping apartment rents 25% below the current market-clearing equilibrium.",
                rubricChecklist = listOf(
                    "Define binding price ceiling below equilibrium price (Pe)",
                    "Analyze shortage (Qd > Qs) and loss of consumer/producer surplus (deadweight loss)",
                    "Discuss secondary effects: black markets, lower maintenance quality, non-price rationing",
                    "Compare alternatives: targeted housing vouchers or expanding housing supply"
                ),
                modelOutline = "1. Define binding ceiling below Pe.\n2. Diagram cue: Qd > Qs gap & DWL triangle.\n3. Short-run vs long-run elasticity (supply becomes more elastic over time, worsening shortages).\n4. Evaluate targeted subsidies vs direct public supply."
            ),
            EssayPrompt(
                id = "essay_p1_02",
                paper = 1,
                chapter = "Supply, Equilibrium & Elasticity",
                title = "Explain how Price Elasticity of Demand and Supply determine the incidence and deadweight loss of an indirect excise tax.",
                marks = 10,
                stimulus = "The government introduces a per-unit excise tax of 20 Taka on sugary beverages, while simultaneously considering a similar tax on insulin.",
                rubricChecklist = listOf(
                    "Distinguish consumer vs producer tax burden using relative elasticities",
                    "Explain why inelastic goods shift most of the tax onto consumers",
                    "Contrast deadweight loss size under elastic vs inelastic demand",
                    "Evaluate equity (regressive burden) vs Pigouvian health goals"
                ),
                modelOutline = "1. Supply shifts up by tax t.\n2. Consumer wedge (Pc - Pe) vs Producer wedge (Pe - Pp).\n3. Elastic demand -> large Q drop & large DWL; inelastic -> small Q drop & high tax revenue.\n4. Conclude why taxing demerit goods works better than taxing essential medicines."
            ),
            EssayPrompt(
                id = "essay_p1_03",
                paper = 1,
                chapter = "Market Structures",
                title = "Compare the efficiency and welfare outcomes of Perfect Competition and Pure Monopoly.",
                marks = 10,
                stimulus = "A competitive regional bus network is acquired by a single private transit operator granted an exclusive 15-year route license.",
                rubricChecklist = listOf(
                    "Compare pricing rule (P = MC in competition vs P > MC at MR = MC in monopoly)",
                    "Contrast productive efficiency (min LRAC) and allocative efficiency",
                    "Identify monopoly deadweight welfare loss and X-inefficiency",
                    "Evaluate counter-arguments: economies of scale (natural monopoly) and R&D innovation"
                ),
                modelOutline = "1. Long-run competitive equilibrium at P = MC = min LRAC.\n2. Monopoly restricts Qm < Qc and charges Pm > Pc.\n3. Discuss consumer surplus transfer & DWL.\n4. Weigh natural monopoly scale economies and price-cap regulation (RPI-X)."
            ),
            EssayPrompt(
                id = "essay_p1_04",
                paper = 1,
                chapter = "Factor Markets & Market Failure",
                title = "Assess market-based and regulatory policies for correcting negative industrial externalities such as river pollution.",
                marks = 10,
                stimulus = "Untreated wastewater from dyeing factories lowers downstream fish yields and raises municipal water treatment costs.",
                rubricChecklist = listOf(
                    "Define negative production externality (MSC = MPC + MEC > MPC)",
                    "Show market overproduction (Qm > Qopt) and welfare loss",
                    "Analyze Pigouvian effluent tax vs tradable emission permits vs command standards",
                    "Evaluate monitoring costs, compliance risk, and shared industrial treatment plants"
                ),
                modelOutline = "1. Divergence between private equilibrium (MPC=MPB) and social optimum (MSC=MSB).\n2. Pigouvian tax equal to MEC at Qopt.\n3. Cap-and-trade equalizes marginal abatement costs.\n4. Address government failure risks and SME support via central effluent plants."
            ),
            EssayPrompt(
                id = "essay_p1_05",
                paper = 1,
                chapter = "Utility & Demand",
                title = "Use Indifference Curve analysis to decompose a price fall into Substitution and Income effects for normal and inferior goods.",
                marks = 10,
                stimulus = "A sharp drop in broadband internet tariffs increases household real purchasing power while changing relative prices against offline entertainment.",
                rubricChecklist = listOf(
                    "Explain budget line pivot and movement to higher indifference curve",
                    "Separate substitution effect (Hicksian compensating line) from income effect",
                    "Show both effects reinforce each other for normal goods",
                    "Contrast inferior goods and the rare Giffen exception"
                ),
                modelOutline = "1. Initial tangency E1 -> pivot outward to E2.\n2. Hypothetical parallel budget line tangent to U1 gives substitution effect (always positive for cheaper good).\n3. Shift back to new budget line gives income effect.\n4. Conclude why downward demand holds except extreme Giffen cases."
            ),
            EssayPrompt(
                id = "essay_p1_06",
                paper = 1,
                chapter = "Costs & Revenue",
                title = "Explain why a profit-maximizing firm may continue operating at an economic loss in the short run, and contrast with the long run.",
                marks = 10,
                stimulus = "During an off-season slump, a mid-sized textile factory earns 420 Taka per unit while average total cost is 480 Taka and average variable cost is 350 Taka.",
                rubricChecklist = listOf(
                    "Identify MR = MC profit-max / loss-min output condition",
                    "Apply the short-run shutdown rule (P >= AVC)",
                    "Quantify contribution margin (420 - 350 = 70 Taka toward fixed costs)",
                    "Contrast long-run exit condition where all costs become variable (P < LRAC)"
                ),
                modelOutline = "1. Shutting down yields loss = TFC; operating yields smaller loss when P > AVC.\n2. Use numerical figures from stimulus.\n3. In the long run, leases expire and capital is variable, forcing exit if P < min LRAC."
            ),

            // Paper 2 Essays
            EssayPrompt(
                id = "essay_p2_01",
                paper = 2,
                chapter = "Inflation & Unemployment",
                title = "Analyze the policy dilemma posed by stagflation (cost-push inflation) and evaluate monetary versus supply-side remedies.",
                marks = 10,
                stimulus = "Global energy and fertilizer price spikes push domestic CPI inflation to 9.5% while industrial output growth slows and urban youth joblessness climbs.",
                rubricChecklist = listOf(
                    "Distinguish cost-push (SRAS left) from demand-pull inflation (AD right)",
                    "Explain why raising interest rates fights inflation at the cost of deeper output/job loss",
                    "Propose supply-side fixes: port logistics, power reliability, farm input productivity",
                    "Evaluate short-run social protection vs long-run inflation expectation anchoring"
                ),
                modelOutline = "1. SRAS shifts left -> higher P and lower Y.\n2. Monetary tightening reduces AD (lowers inflation but worsens unemployment along SRPC).\n3. Targeted supply-side policies shift SRAS right.\n4. Balanced short-term safety nets + medium-term productivity reforms."
            ),
            EssayPrompt(
                id = "essay_p2_02",
                paper = 2,
                chapter = "Money, Banking & Monetary Policy",
                title = "Examine how the Central Bank uses Open Market Operations and Reserve Ratios to control inflation, and discuss key limitations.",
                marks = 10,
                stimulus = "Rapid private credit growth and excess liquidity have fueled asset and consumer price pressures over the past four quarters.",
                rubricChecklist = listOf(
                    "Explain bond sales in OMO and CRR/policy rate hikes on bank reserves & lending rates",
                    "Trace transmission via investment (I), consumption (C), and Aggregate Demand",
                    "Evaluate constraints: informal cash economy, non-performing loans, fiscal dominance, lags",
                    "Discuss coordination between monetary tightening and fiscal discipline"
                ),
                modelOutline = "1. Central bank sells treasury securities -> drains commercial bank reserves -> raises interbank/lending rates.\n2. Credit multiplier 1/CRR falls if CRR rises.\n3. Limitations: cash outside banks, weak rate sensitivity, policy lags (12-18 months).\n4. Conclude on central bank credibility."
            ),
            EssayPrompt(
                id = "essay_p2_03",
                paper = 2,
                chapter = "Fiscal Policy & Budget",
                title = "Evaluate the trade-offs of expansionary deficit-financed fiscal policy in a developing economy.",
                marks = 10,
                stimulus = "To accelerate growth after a global slowdown, the Finance Ministry proposes expanding the Annual Development Programme (ADP) by 18% funded mostly via domestic bank borrowing.",
                rubricChecklist = listOf(
                    "Explain Keynesian spending multiplier (k = 1 / (s + t + m)) on AD and jobs",
                    "Analyze financial crowding out if government borrows heavily from commercial banks",
                    "Distinguish productive infrastructure (crowding IN) vs recurrent waste",
                    "Address tax-to-GDP mobilization and debt sustainability"
                ),
                modelOutline = "1. Multiplier boosts Y and employment when spare capacity exists.\n2. Domestic bank borrowing raises interest rates and squeezes private SME credit (crowding out).\n3. Quality of ADP spending determines long-run LRAS expansion.\n4. Recommend broadening direct tax compliance."
            ),
            EssayPrompt(
                id = "essay_p2_04",
                paper = 2,
                chapter = "International Trade & BoP",
                title = "Assess whether currency depreciation can resolve a persistent Balance of Payments Current Account deficit.",
                marks = 10,
                stimulus = "Rising machinery and fuel import bills have widened the trade deficit and pressured official foreign exchange reserves.",
                rubricChecklist = listOf(
                    "Define depreciation and how it lowers foreign-currency export prices and raises import prices",
                    "Apply the Marshall-Lerner Condition (|PEDx| + |PEDm| > 1) and J-curve lag",
                    "Evaluate imported inflation risk when energy/raw materials are price-inelastic",
                    "Complement exchange flexibility with export diversification and formal remittance incentives"
                ),
                modelOutline = "1. Expenditure-switching mechanism.\n2. Short-run J-curve worsening vs medium-run Marshall-Lerner improvement.\n3. Developing country caveat: inelastic fuel/capital imports + pass-through inflation.\n4. Conclude with structural export diversification (IT, pharma, leather) and formal remittance channels."
            ),
            EssayPrompt(
                id = "essay_p2_05",
                paper = 2,
                chapter = "Agriculture, Industry & Growth",
                title = "Analyze strategies to modernize agriculture and build backward-linked industrialization to avoid the Middle-Income Trap.",
                marks = 10,
                stimulus = "Despite strong garment export volumes, farm post-harvest spoilage remains high and manufacturing relies heavily on imported intermediate fabrics and low-wage assembly.",
                rubricChecklist = listOf(
                    "Link farm mechanization, crop diversification, and cold-chain storage to rural income",
                    "Explain backward linkages and domestic value addition in export industries",
                    "Use Solow / TFP logic: moving from cheap labor to R&D, skills, and technology",
                    "Assess infrastructure, SME finance, and institutional reforms"
                ),
                modelOutline = "1. Lewis structural transformation + modernizing farm yields & cold chains.\n2. Developing spinning, dyeing, agro-processing, and electronics clusters.\n3. Solow insight: TFP & human capital overcome diminishing returns to capital.\n4. Conclude with TVET & export upgrading."
            ),
            EssayPrompt(
                id = "essay_p2_06",
                paper = 2,
                chapter = "Human Capital, Poverty & Sustainability",
                title = "Discuss why GDP growth alone is insufficient for economic development, and propose policies for inclusive, climate-resilient progress.",
                marks = 10,
                stimulus = "Annual GDP growth averaged 6.5% over a decade, yet the Gini coefficient rose from 0.34 to 0.46 and coastal agricultural districts face worsening salinity.",
                rubricChecklist = listOf(
                    "Contrast GDP per capita with HDI, Gini coefficient, and Amartya Sen's Capability Approach",
                    "Analyze why growth can widen inequality without progressive fiscal & human-capital policy",
                    "Propose TVET, female labor participation, and targeted social safety nets (CCTs)",
                    "Integrate climate adaptation and green transition for sustainable development"
                ),
                modelOutline = "1. Growth vs multidimensional development (health, education, agency).\n2. Lorenz curve shift / Kuznets inequality pressures.\n3. Inclusive pillars: quality public schools, TVET for demographic dividend, progressive direct taxation.\n4. Climate-resilient crops, coastal embankments, and green finance."
            )
        )
    }
}
