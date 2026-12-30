package io.github.karino2.tangocho

sealed class DeckLine {
    data class Comment(val text: String) : DeckLine()
    object Blank : DeckLine()
    data class Card(val card: Flashcard) : DeckLine()
}
