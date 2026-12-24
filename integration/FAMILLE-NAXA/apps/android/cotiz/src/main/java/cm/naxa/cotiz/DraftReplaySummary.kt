package cm.naxa.cotiz

/** Only describes acknowledged and local draft states; never changes a receipt or queued action. */
internal fun draftReplaySummary(acknowledged: Int, remaining: Int, hasConflict: Boolean, english: Boolean): String =
    when {
        hasConflict -> if (english) "A conflict blocked sync. Review the drafts." else "Un conflit bloque la reprise. Vérifiez les brouillons."
        remaining > 0 -> if (english) "$acknowledged synced, $remaining still pending." else "$acknowledged synchronisés, $remaining encore en attente."
        acknowledged == 0 -> if (english) "No drafts waiting to sync." else "Aucun brouillon en attente."
        else -> if (english) "$acknowledged draft(s) synced." else "$acknowledged brouillon(s) synchronisé(s)."
    }
