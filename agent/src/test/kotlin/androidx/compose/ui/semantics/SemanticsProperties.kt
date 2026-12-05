package androidx.compose.ui.semantics

object SemanticsProperties {
    val TestTag = SemanticsPropertyKey<String>("TestTag")
    val ContentDescription = SemanticsPropertyKey<List<String>>("ContentDescription")
    val Text = SemanticsPropertyKey<List<String>>("Text")
    val IsPopup = SemanticsPropertyKey<Unit>("IsPopup")
    val IsDialog = SemanticsPropertyKey<Unit>("IsDialog")
    val Selected = SemanticsPropertyKey<Boolean>("Selected")
    val Role = SemanticsPropertyKey<Role>("Role")
}
