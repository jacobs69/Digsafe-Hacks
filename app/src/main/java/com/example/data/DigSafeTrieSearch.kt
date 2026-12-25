package com.example.data

import com.example.viewmodel.DigSafeWorkspaceData
import kotlin.math.ln

/**
 * Reference to a live Firestore entity indexed inside the DigSafe Trie.
 */
data class TriePosting(
    val entityType: String, // ROAD, PROPOSAL, CONFLICT, ADVISORY, INSPECTION, REPORT, CONTRACT
    val entityId: String,
    val baseWeight: Double,
    val displayKeyword: String
)

private class TrieNode {
    val children = HashMap<Char, TrieNode>()
    val postings = mutableListOf<TriePosting>()
    var isWordEnd: Boolean = false
}

/**
 * DSA Trie (Prefix Tree) supporting O(L) exact and prefix lookups across
 * Mumbai road names, wards, corridors, proposals, agencies, and reports.
 */
class KeywordTrie {
    private val root = TrieNode()
    private val termDocFrequency = HashMap<String, Int>()
    private val seenTermEntity = HashSet<String>()

    fun insert(rawTerm: String, posting: TriePosting) {
        val term = normalizeToken(rawTerm)
        if (term.length < 2) return
        var node = root
        for (ch in term) {
            node = node.children.getOrPut(ch) { TrieNode() }
        }
        node.isWordEnd = true
        node.postings.add(posting)

        val key = "$term|${posting.entityType}|${posting.entityId}"
        if (seenTermEntity.add(key)) {
            termDocFrequency[term] = (termDocFrequency[term] ?: 0) + 1
        }
    }

    /** Exact keyword match in O(L). */
    fun findExact(rawTerm: String): List<TriePosting> {
        val term = normalizeToken(rawTerm)
        if (term.length < 2) return emptyList()
        var node = root
        for (ch in term) {
            node = node.children[ch] ?: return emptyList()
        }
        return if (node.isWordEnd) node.postings else emptyList()
    }

    /** Prefix match in O(L + K) capped so very short prefixes don't flood scoring. */
    fun findPrefix(rawPrefix: String, maxMatches: Int = 24): List<Pair<String, List<TriePosting>>> {
        val prefix = normalizeToken(rawPrefix)
        if (prefix.length < 3) return emptyList()
        var node = root
        for (ch in prefix) {
            node = node.children[ch] ?: return emptyList()
        }
        val results = mutableListOf<Pair<String, List<TriePosting>>>()
        val buffer = StringBuilder(prefix)
        collectSubtree(node, buffer, results, maxMatches)
        return results
    }

    fun documentFrequency(rawTerm: String): Int {
        return termDocFrequency[normalizeToken(rawTerm)] ?: 0
    }

    private fun collectSubtree(
        node: TrieNode,
        buffer: StringBuilder,
        out: MutableList<Pair<String, List<TriePosting>>>,
        maxMatches: Int
    ) {
        if (out.size >= maxMatches) return
        if (node.isWordEnd && node.postings.isNotEmpty()) {
            out.add(buffer.toString() to node.postings)
        }
        for ((ch, child) in node.children) {
            buffer.append(ch)
            collectSubtree(child, buffer, out, maxMatches)
            buffer.deleteCharAt(buffer.length - 1)
            if (out.size >= maxMatches) return
        }
    }

    companion object {
        fun normalizeToken(input: String): String =
            input.lowercase().replace(Regex("[^a-z0-9]"), "")
    }
}

/**
 * Output from running the Trie + SEO relevance ranking model on a citizen or official query.
 */
data class TrieSeoSearchResult(
    val detectedKeywords: List<String>,
    val matchedRoads: List<RoadSegment>,
    val matchedProposals: List<WorkProposal>,
    val matchedConflicts: List<ConflictAlert>,
    val matchedAdvisories: List<TrafficAdvisory>,
    val matchedInspections: List<RestorationInspection>,
    val matchedReports: List<CitizenReport>,
    val matchedContracts: List<ContractRecord>,
    val focusedContextText: String,
    val instantAnswerText: String
) {
    val hasMatches: Boolean
        get() = matchedRoads.isNotEmpty() ||
            matchedProposals.isNotEmpty() ||
            matchedConflicts.isNotEmpty() ||
            matchedAdvisories.isNotEmpty() ||
            matchedInspections.isNotEmpty() ||
            matchedReports.isNotEmpty() ||
            matchedContracts.isNotEmpty()
}

/**
 * Combines a Trie (DSA prefix tree) with an SEO-inspired TF-IDF weighted scoring model.
 * Extracts specific high-value keywords from long natural-language sentences such as:
 * "show me details about bandra road please" -> detects "Bandra" and returns matching records.
 */
object DigSafeTrieSeoEngine {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
        "in", "on", "at", "to", "for", "of", "with", "by", "from", "about",
        "as", "into", "like", "through", "after", "over", "between", "out",
        "against", "during", "without", "before", "under", "around", "among",
        "me", "my", "we", "our", "you", "your", "it", "its", "this", "that",
        "these", "those", "show", "tell", "give", "find", "get", "check",
        "please", "pls", "plz", "details", "detail", "info", "information",
        "what", "whats", "which", "who", "where", "when", "why", "how",
        "can", "could", "would", "should", "will", "do", "does", "did",
        "want", "need", "know", "see", "view", "list", "all", "any", "some",
        "road", "roads", "rd", "marg", "street", "st", "lane", "area", "near",
        "work", "works", "going", "happening", "current", "currently", "now",
        "status", "update", "updates", "hi", "hello", "hey", "sir", "madam",
        "there", "here", "and", "or", "but", "if", "so", "than", "then",
        "very", "just", "also", "have", "has", "had", "much", "many", "more"
    )

    private val UTILITY_SYNONYMS = mapOf(
        "water" to "water",
        "pipe" to "water",
        "pipeline" to "water",
        "hydraulic" to "water",
        "power" to "electricity",
        "electric" to "electricity",
        "electricity" to "electricity",
        "cable" to "electricity",
        "adani" to "electricity",
        "tata" to "electricity",
        "best" to "electricity",
        "fibre" to "telecom",
        "fiber" to "telecom",
        "telecom" to "telecom",
        "jio" to "telecom",
        "airtel" to "telecom",
        "internet" to "telecom",
        "broadband" to "telecom",
        "gas" to "gas",
        "mgl" to "gas",
        "mahanagar" to "gas",
        "sewer" to "sewerage",
        "sewerage" to "sewerage",
        "drain" to "sewerage",
        "drainage" to "sewerage",
        "gutter" to "sewerage"
    )

    private val INTENT_OVERLAP_TERMS = setOf("overlap", "conflict", "clash", "double", "repeat", "same")
    private val INTENT_TRAFFIC_TERMS = setOf("traffic", "diversion", "route", "closed", "closure", "jam", "police", "advisory", "alternate")
    private val INTENT_RESTORE_TERMS = setOf("restore", "restoration", "quality", "inspect", "inspection", "reopen", "repair", "crack", "pothole", "defects", "defect", "score", "rating")
    private val INTENT_REPORT_TERMS = setOf("report", "reports", "complaint", "complaints", "issue", "issues", "citizen")

    fun analyzeQuery(query: String, data: DigSafeWorkspaceData): TrieSeoSearchResult {
        val trie = KeywordTrie()
        val totalDocs = (data.roads.size + data.proposals.size + data.conflicts.size +
            data.trafficAdvisories.size + data.inspections.size + data.citizenReports.size +
            data.contracts.size).coerceAtLeast(1)

        // 1. Index all live Firestore entities into the Trie
        data.roads.forEach { road ->
            val id = road.roadCode
            indexCorridorAliases(trie, road.roadCode, "ROAD", id)
            indexTokens(trie, road.roadCode, TriePosting("ROAD", id, 10.0, road.roadCode))
            indexTokens(trie, road.name, TriePosting("ROAD", id, 8.0, road.name))
            indexTokens(trie, road.ward, TriePosting("ROAD", id, 5.5, road.ward))
            indexTokens(trie, road.city, TriePosting("ROAD", id, 2.5, road.city))
            road.utilities.forEach { u ->
                trie.insert(u, TriePosting("ROAD", id, 3.0, u.lowercase().replaceFirstChar { it.uppercase() }))
            }
        }

        data.proposals.forEach { prop ->
            val id = prop.id.ifBlank { prop.proposalCode }
            indexCorridorAliases(trie, prop.roadId, "PROPOSAL", id)
            indexTokens(trie, prop.proposalCode, TriePosting("PROPOSAL", id, 9.5, prop.proposalCode))
            indexTokens(trie, prop.projectName, TriePosting("PROPOSAL", id, 7.5, prop.projectName))
            indexTokens(trie, prop.roadName, TriePosting("PROPOSAL", id, 6.5, prop.roadName))
            indexTokens(trie, prop.ward, TriePosting("PROPOSAL", id, 4.5, prop.ward))
            indexTokens(trie, prop.agencyName, TriePosting("PROPOSAL", id, 5.0, prop.agencyName))
            indexTokens(trie, prop.contractorName, TriePosting("PROPOSAL", id, 5.0, prop.contractorName))
            trie.insert(prop.utilityCategory, TriePosting("PROPOSAL", id, 4.0, prop.utilityCategory.lowercase().replaceFirstChar { it.uppercase() }))
        }

        data.conflicts.forEach { conf ->
            val id = conf.conflictId
            indexCorridorAliases(trie, conf.roadId, "CONFLICT", id)
            indexTokens(trie, conf.conflictId, TriePosting("CONFLICT", id, 9.0, conf.conflictId))
            indexTokens(trie, conf.roadName, TriePosting("CONFLICT", id, 7.0, conf.roadName))
            indexTokens(trie, conf.ward, TriePosting("CONFLICT", id, 4.5, conf.ward))
            conf.agencies.forEach { ag ->
                indexTokens(trie, ag, TriePosting("CONFLICT", id, 4.0, ag))
            }
        }

        data.trafficAdvisories.forEach { adv ->
            val id = adv.id.ifBlank { adv.advisoryCode }
            indexCorridorAliases(trie, adv.roadId, "ADVISORY", id)
            indexTokens(trie, adv.advisoryCode, TriePosting("ADVISORY", id, 8.0, adv.advisoryCode))
            indexTokens(trie, adv.roadName, TriePosting("ADVISORY", id, 6.5, adv.roadName))
            indexTokens(trie, adv.ward, TriePosting("ADVISORY", id, 4.5, adv.ward))
            indexTokens(trie, adv.responsibleAgency, TriePosting("ADVISORY", id, 4.0, adv.responsibleAgency))
        }

        data.inspections.forEach { insp ->
            val id = insp.id.ifBlank { insp.inspectionCode }
            indexCorridorAliases(trie, insp.roadId, "INSPECTION", id)
            indexTokens(trie, insp.inspectionCode, TriePosting("INSPECTION", id, 8.5, insp.inspectionCode))
            indexTokens(trie, insp.roadName, TriePosting("INSPECTION", id, 6.0, insp.roadName))
            indexTokens(trie, insp.projectName, TriePosting("INSPECTION", id, 6.0, insp.projectName))
            indexTokens(trie, insp.contractorName, TriePosting("INSPECTION", id, 5.0, insp.contractorName))
        }

        data.citizenReports.forEach { rep ->
            val id = rep.id.ifBlank { rep.reportCode }
            indexCorridorAliases(trie, rep.roadId, "REPORT", id)
            indexTokens(trie, rep.reportCode, TriePosting("REPORT", id, 8.5, rep.reportCode))
            indexTokens(trie, rep.roadName, TriePosting("REPORT", id, 6.0, rep.roadName))
            indexTokens(trie, rep.ward, TriePosting("REPORT", id, 4.5, rep.ward))
            indexTokens(trie, rep.description, TriePosting("REPORT", id, 3.0, rep.roadName))
        }

        data.contracts.forEach { con ->
            val id = con.id.ifBlank { con.contractCode }
            indexCorridorAliases(trie, con.roadId, "CONTRACT", id)
            indexTokens(trie, con.contractCode, TriePosting("CONTRACT", id, 9.0, con.contractCode))
            indexTokens(trie, con.projectName, TriePosting("CONTRACT", id, 6.5, con.projectName))
            indexTokens(trie, con.contractorName, TriePosting("CONTRACT", id, 5.5, con.contractorName))
            indexTokens(trie, con.awardingOrg, TriePosting("CONTRACT", id, 4.5, con.awardingOrg))
        }

        // 2. Tokenize query, extract meaningful SEO keywords & bigrams
        val rawWords = query.lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val intentTokens = rawWords.toSet()
        val hasOverlapIntent = intentTokens.any { it in INTENT_OVERLAP_TERMS }
        val hasTrafficIntent = intentTokens.any { it in INTENT_TRAFFIC_TERMS }
        val hasRestoreIntent = intentTokens.any { it in INTENT_RESTORE_TERMS }
        val hasReportIntent = intentTokens.any { it in INTENT_REPORT_TERMS }

        val candidateTokens = buildList {
            // Preserve full hyphenated road codes like WL-ROAD-01
            Regex("[a-z]{2,4}-(?:road|prop|con|insp|cit|anom|conf)-[a-z0-9-]+", RegexOption.IGNORE_CASE)
                .findAll(query).forEach { add(it.value.lowercase()) }

            // Individual non-stopword tokens + utility synonym expansion
            for (word in rawWords) {
                val clean = KeywordTrie.normalizeToken(word)
                if (clean.length < 2) continue
                if (word in STOP_WORDS || clean in STOP_WORDS) continue
                add(clean)
                UTILITY_SYNONYMS[clean]?.let { syn ->
                    if (syn != clean) add(syn)
                }
            }
        }.distinct()

        // 3. Run Trie exact + prefix lookups and score entities with TF-IDF / SEO weights
        val scores = HashMap<Pair<String, String>, Double>()
        val matchedKeywordsOrdered = LinkedHashSet<String>()

        fun addPostingScore(posting: TriePosting, rawTerm: String, matchMultiplier: Double) {
            val df = trie.documentFrequency(rawTerm).coerceAtLeast(1)
            val idf = ln((totalDocs + 1.0) / (df.toDouble() + 0.5)) + 1.0
            val key = posting.entityType to posting.entityId
            scores[key] = (scores[key] ?: 0.0) + (posting.baseWeight * idf * matchMultiplier)
        }

        for (token in candidateTokens) {
            val exact = trie.findExact(token)
            if (exact.isNotEmpty()) {
                matchedKeywordsOrdered.add(formatKeywordLabel(token))
                exact.forEach { addPostingScore(it, token, 1.8) }
            } else {
                val prefixMatches = trie.findPrefix(token, maxMatches = 16)
                if (prefixMatches.isNotEmpty()) {
                    matchedKeywordsOrdered.add(formatKeywordLabel(token))
                    prefixMatches.forEach { (matchedTerm, postings) ->
                        postings.forEach { addPostingScore(it, matchedTerm, 1.0) }
                    }
                }
            }
        }

        // Cross-link: if a Road scored high, boost related proposals/conflicts/advisories/inspections/reports on that roadCode!
        val topRoadCodes = scores.entries
            .filter { it.key.first == "ROAD" }
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key.second to it.value }
            .toMap()

        if (topRoadCodes.isNotEmpty()) {
            data.proposals.forEach { p ->
                topRoadCodes[p.roadId]?.let { roadScore ->
                    val k = "PROPOSAL" to p.id.ifBlank { p.proposalCode }
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.45
                }
            }
            data.conflicts.forEach { c ->
                topRoadCodes[c.roadId]?.let { roadScore ->
                    val k = "CONFLICT" to c.conflictId
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.55
                }
            }
            data.trafficAdvisories.forEach { a ->
                topRoadCodes[a.roadId]?.let { roadScore ->
                    val k = "ADVISORY" to a.id.ifBlank { a.advisoryCode }
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.45
                }
            }
            data.inspections.forEach { i ->
                topRoadCodes[i.roadId]?.let { roadScore ->
                    val k = "INSPECTION" to i.id.ifBlank { i.inspectionCode }
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.40
                }
            }
            data.citizenReports.forEach { r ->
                topRoadCodes[r.roadId]?.let { roadScore ->
                    val k = "REPORT" to r.id.ifBlank { r.reportCode }
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.40
                }
            }
            data.contracts.forEach { c ->
                topRoadCodes[c.roadId]?.let { roadScore ->
                    val k = "CONTRACT" to c.id.ifBlank { c.contractCode }
                    scores[k] = (scores[k] ?: 0.0) + roadScore * 0.35
                }
            }
        }

        // 4. Rank and collect top matching records
        fun topIds(type: String, limit: Int): List<String> =
            scores.entries
                .filter { it.key.first == type && it.value > 0.0 }
                .sortedByDescending { it.value }
                .take(limit)
                .map { it.key.second }

        val roadMap = data.roads.associateBy { it.roadCode }
        val propMap = data.proposals.associateBy { it.id.ifBlank { it.proposalCode } }
        val confMap = data.conflicts.associateBy { it.conflictId }
        val advMap = data.trafficAdvisories.associateBy { it.id.ifBlank { it.advisoryCode } }
        val inspMap = data.inspections.associateBy { it.id.ifBlank { it.inspectionCode } }
        val repMap = data.citizenReports.associateBy { it.id.ifBlank { it.reportCode } }
        val conMap = data.contracts.associateBy { it.id.ifBlank { it.contractCode } }

        var matchedRoads = topIds("ROAD", 4).mapNotNull { roadMap[it] }
        var matchedProposals = topIds("PROPOSAL", 6).mapNotNull { propMap[it] }
        var matchedConflicts = topIds("CONFLICT", 4).mapNotNull { confMap[it] }
        var matchedAdvisories = topIds("ADVISORY", 4).mapNotNull { advMap[it] }
        var matchedInspections = topIds("INSPECTION", 4).mapNotNull { inspMap[it] }
        var matchedReports = topIds("REPORT", 4).mapNotNull { repMap[it] }
        val matchedContracts = topIds("CONTRACT", 4).mapNotNull { conMap[it] }

        // Intent fallbacks when user asks general topic questions without a locality keyword
        val detectedKeywords = matchedKeywordsOrdered.toMutableList()
        if (matchedRoads.isEmpty() && matchedProposals.isEmpty() && matchedConflicts.isEmpty()) {
            if (hasOverlapIntent) {
                matchedConflicts = data.conflicts.take(5)
                detectedKeywords.add("Overlaps")
            }
            if (hasTrafficIntent) {
                matchedAdvisories = data.trafficAdvisories.take(5)
                detectedKeywords.add("Traffic")
            }
            if (hasRestoreIntent) {
                matchedInspections = data.inspections.take(5)
                detectedKeywords.add("Restoration")
            }
            if (hasReportIntent) {
                matchedReports = data.citizenReports.take(5)
                detectedKeywords.add("Reports")
            }
            if (matchedConflicts.isEmpty() && matchedAdvisories.isEmpty() &&
                matchedInspections.isEmpty() && matchedReports.isEmpty()
            ) {
                matchedRoads = data.roads.sortedByDescending { it.reiScore }.take(3)
                matchedConflicts = data.conflicts.take(3)
            }
        }

        // 5. Build focused context for Gemini AI + clean instant answer for citizen readability
        val focusedContext = buildFocusedContext(detectedKeywords, matchedRoads, matchedProposals, matchedConflicts, matchedAdvisories, matchedInspections, matchedReports, matchedContracts, data)
        val instantAnswer = buildCleanCitizenAnswer(query, detectedKeywords, matchedRoads, matchedProposals, matchedConflicts, matchedAdvisories, matchedInspections, matchedReports, data)

        return TrieSeoSearchResult(
            detectedKeywords = detectedKeywords.take(6),
            matchedRoads = matchedRoads,
            matchedProposals = matchedProposals,
            matchedConflicts = matchedConflicts,
            matchedAdvisories = matchedAdvisories,
            matchedInspections = matchedInspections,
            matchedReports = matchedReports,
            matchedContracts = matchedContracts,
            focusedContextText = focusedContext,
            instantAnswerText = instantAnswer
        )
    }

    private fun indexCorridorAliases(trie: KeywordTrie, roadCode: String, type: String, entityId: String) {
        when {
            roadCode.startsWith("WL-") -> {
                trie.insert("western", TriePosting(type, entityId, 5.0, "Western"))
                trie.insert("wl", TriePosting(type, entityId, 4.0, "Western"))
            }
            roadCode.startsWith("CL-") -> {
                trie.insert("central", TriePosting(type, entityId, 5.0, "Central"))
                trie.insert("cl", TriePosting(type, entityId, 4.0, "Central"))
            }
            roadCode.startsWith("HL-") -> {
                trie.insert("harbour", TriePosting(type, entityId, 5.0, "Harbour"))
                trie.insert("harbor", TriePosting(type, entityId, 5.0, "Harbour"))
                trie.insert("hl", TriePosting(type, entityId, 4.0, "Harbour"))
            }
        }
    }

    private fun indexTokens(trie: KeywordTrie, text: String, posting: TriePosting) {
        if (text.isBlank()) return
        // Index full normalized code when it looks like WL-ROAD-01
        val compact = KeywordTrie.normalizeToken(text)
        if (text.contains("-") && compact.length in 4..20) {
            trie.insert(compact, posting)
        }
        text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .forEach { raw ->
                if (raw.length >= 2 && raw !in STOP_WORDS) {
                    trie.insert(raw, posting)
                }
            }
    }

    private fun formatKeywordLabel(token: String): String = when (token.lowercase()) {
        "sv" -> "S.V. Road"
        "wl" -> "Western Line"
        "cl" -> "Central Line"
        "hl" -> "Harbour Line"
        "csmt" -> "CSMT"
        "bkc" -> "BKC"
        "bmc" -> "BMC"
        "rei" -> "REI"
        else -> token.replaceFirstChar { it.uppercase() }
    }

    private fun buildFocusedContext(
        keywords: List<String>,
        roads: List<RoadSegment>,
        proposals: List<WorkProposal>,
        conflicts: List<ConflictAlert>,
        advisories: List<TrafficAdvisory>,
        inspections: List<RestorationInspection>,
        reports: List<CitizenReport>,
        contracts: List<ContractRecord>,
        data: DigSafeWorkspaceData
    ): String = buildString {
        appendLine("DETECTED KEYWORDS (TRIE + SEO): ${keywords.joinToString(", ").ifBlank { "General overview" }}")
        appendLine("WORKSPACE SUMMARY: ${data.totalRoads} roads, ${data.proposals.size} proposals, ${data.conflicts.size} overlaps, ${data.trafficAdvisories.size} advisories, ${data.citizenReports.size} citizen reports.")
        if (roads.isNotEmpty()) {
            appendLine("MATCHED ROADS: " + roads.joinToString("; ") {
                "${it.roadCode} (${it.name}, ${it.ward}): status=${it.status}, condition=${it.condition}, digs=${it.excavationCount}, length=${it.lengthKm}km, REI=${"%.2f".format(it.reiScore)}, utilities=${it.utilities.joinToString("/")}"
            })
        }
        if (proposals.isNotEmpty()) {
            appendLine("MATCHED PROPOSALS: " + proposals.joinToString("; ") {
                "${it.proposalCode} '${it.projectName}' on ${it.roadId} (${it.roadName}): agency=${it.agencyName}, utility=${it.utilityCategory}, window=${it.startDate} to ${it.endDate}, status=${it.status}, progress=${it.verifiedProgressPct}% verified (${it.reportedProgressPct}% reported)"
            })
        }
        if (conflicts.isNotEmpty()) {
            appendLine("MATCHED OVERLAP CONFLICTS: " + conflicts.joinToString("; ") {
                "${it.conflictId} on ${it.roadId} (${it.roadName}): ${it.agencies.joinToString(" + ")} [${it.dateWindow}] — ${it.explanation}"
            })
        }
        if (advisories.isNotEmpty()) {
            appendLine("MATCHED TRAFFIC ADVISORIES: " + advisories.joinToString("; ") {
                "${it.advisoryCode} on ${it.roadId}: ${it.laneClosure}, alt=${it.alternativeRoute}, impact=${it.trafficImpact}, status=${it.status}"
            })
        }
        if (inspections.isNotEmpty()) {
            appendLine("MATCHED INSPECTIONS: " + inspections.joinToString("; ") {
                "${it.inspectionCode} on ${it.roadId} (${it.contractorName}): status=${it.status}, QS=${it.qualityScore}/100, checklist=${it.checklistCompleted}/7"
            })
        }
        if (reports.isNotEmpty()) {
            appendLine("MATCHED CITIZEN REPORTS: " + reports.joinToString("; ") {
                "${it.reportCode} on ${it.roadId}: ${it.category} — ${it.status} (${it.description.take(80)})"
            })
        }
        if (contracts.isNotEmpty()) {
            appendLine("MATCHED CONTRACTS: " + contracts.joinToString("; ") {
                "${it.contractCode} (${it.roadId}, ${it.contractorName}): rev=${IndianFormatters.formatInrCompact(it.revisedAmountInr)}, status=${it.status}"
            })
        }
        append("FORMAT INSTRUCTION: Write plain clean text with short headings and bullet points using • only. Do NOT use markdown symbols like ###, **, or backticks.")
    }

    private fun buildCleanCitizenAnswer(
        query: String,
        keywords: List<String>,
        roads: List<RoadSegment>,
        proposals: List<WorkProposal>,
        conflicts: List<ConflictAlert>,
        advisories: List<TrafficAdvisory>,
        inspections: List<RestorationInspection>,
        reports: List<CitizenReport>,
        data: DigSafeWorkspaceData
    ): String = buildString {
        val kwLine = if (keywords.isNotEmpty()) {
            "Detected: ${keywords.joinToString(", ")}"
        } else {
            "Showing live Mumbai roadwork overview"
        }
        appendLine(kwLine)
        appendLine()

        if (roads.isNotEmpty()) {
            appendLine("Roads")
            roads.forEach { r ->
                val prettyStatus = r.status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                val prettyCondition = r.condition.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                appendLine("• ${r.name} (${r.roadCode}, ${r.ward})")
                appendLine("  Status: $prettyStatus · Condition: $prettyCondition")
                appendLine("  Length: ${r.lengthKm} km · Digs: ${r.excavationCount} · REI: ${"%.2f".format(r.reiScore)}")
                if (r.utilities.isNotEmpty()) {
                    appendLine("  Utilities: ${r.utilities.joinToString(", ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }}")
                }
            }
            appendLine()
        }

        if (conflicts.isNotEmpty()) {
            appendLine("Active Overlaps (${conflicts.size})")
            conflicts.forEach { c ->
                appendLine("• ${c.roadName}: ${c.agencies.joinToString(", ")}")
                appendLine("  Window: ${c.dateWindow} · ${c.severity} severity")
            }
            appendLine()
        }

        if (proposals.isNotEmpty()) {
            appendLine("Projects & Roadwork (${proposals.size})")
            proposals.forEach { p ->
                val prettyStatus = p.status.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                appendLine("• ${p.projectName} (${p.proposalCode})")
                appendLine("  ${p.agencyName} · ${p.utilityCategory.lowercase().replaceFirstChar { it.uppercase() }} · $prettyStatus")
                appendLine("  Dates: ${IndianFormatters.formatIsoToIndianDate(p.startDate)} – ${IndianFormatters.formatIsoToIndianDate(p.endDate)}")
            }
            appendLine()
        }

        if (advisories.isNotEmpty()) {
            appendLine("Traffic & Diversions (${advisories.size})")
            advisories.forEach { a ->
                appendLine("• ${a.roadName}: ${a.laneClosure}")
                appendLine("  Alternate route: ${a.alternativeRoute}")
            }
            appendLine()
        }

        if (inspections.isNotEmpty()) {
            appendLine("Restoration Quality (${inspections.size})")
            inspections.forEach { i ->
                appendLine("• ${i.roadName} (${i.contractorName}) — ${i.statusEnum.label}, Score ${i.qualityScore}/100")
            }
            appendLine()
        }

        if (reports.isNotEmpty()) {
            appendLine("Citizen Reports (${reports.size})")
            reports.forEach { r ->
                val photoNote = if (r.photoBase64.isNotBlank()) " [Photo saved]" else ""
                appendLine("• ${r.roadName}: ${CitizenIssueCategory.safeFrom(r.category).label} — ${r.status}$photoNote")
            }
            appendLine()
        }

        if (roads.isEmpty() && conflicts.isEmpty() && proposals.isEmpty() &&
            advisories.isEmpty() && inspections.isEmpty() && reports.isEmpty()
        ) {
            appendLine("No exact match found for \"$query\" across ${data.totalRoads} roads and ${data.proposals.size} projects. Try a locality like Bandra, Dadar, Andheri, Kurla, Chembur, or Goregaon.")
        }
    }.trim()
}
