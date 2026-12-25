package com.example.data

import kotlin.random.Random

object CameoGameEngine {

    private val ROOM_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val BOT_NAMES = listOf("DasherBot", "CometAce", "Frosty7", "TinselKing", "Blitzen", "Snowdrift", "Starlight")

    fun botIdFor(name: String): String {
        val slug = name.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_").trim('_').take(64)
        return slug.ifBlank { "holiday_bot" }
    }

    fun generateRoomCode(): String = buildString {
        repeat(6) {
            append(ROOM_CODE_CHARS[Random.nextInt(ROOM_CODE_CHARS.length)])
        }
    }

    fun createShuffledDeck(numDecks: Int = 1): List<PlayingCard> {
        val suits = listOf("♠", "♥", "♦", "♣")
        val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
        val deck = mutableListOf<PlayingCard>()

        for (d in 0 until numDecks) {
            for (suit in suits) {
                for (rank in ranks) {
                    deck.add(
                        PlayingCard(
                            cardId = "${d}_${rank}${suit}_${Random.nextInt(1000, 9999)}",
                            rank = rank,
                            suit = suit,
                            joker = false
                        )
                    )
                }
            }
            deck.add(PlayingCard(cardId = "${d}_JOKER1", rank = "JOKER", suit = "★", joker = true))
            deck.add(PlayingCard(cardId = "${d}_JOKER2", rank = "JOKER", suit = "☆", joker = true))
        }

        deck.shuffle()
        return deck
    }

    fun getCardPoints(card: PlayingCard?): Int {
        if (card == null) return 0
        if (card.joker || card.rank == "JOKER") return 0
        return when (card.rank) {
            "A" -> 1
            "K" -> if (card.suit == "♥" || card.suit == "♦") -1 else 10
            "J", "Q" -> 10
            else -> card.rank.toIntOrNull() ?: 0
        }
    }

    fun getHandScore(cards: List<PlayingCard>): Int = cards.sumOf { getCardPoints(it) }

    fun getPowerType(card: PlayingCard?): String? {
        if (card == null || card.joker) return null
        return when {
            card.rank == "7" || card.rank == "8" -> "peek_own"
            card.rank == "9" || card.rank == "10" -> "spy_opp"
            card.rank == "J" || card.rank == "Q" -> "blind_swap"
            card.rank == "K" && (card.suit == "♠" || card.suit == "♣") -> "king_swap"
            else -> null
        }
    }

    fun initialPowerStepFor(powerType: String?): PowerStep? = when (powerType) {
        "peek_own" -> PowerStep.PEEK_OWN
        "spy_opp" -> PowerStep.SPY_OPP
        "blind_swap" -> PowerStep.BLIND_OWN
        "king_swap" -> PowerStep.KING_OWN
        else -> null
    }

    fun formatPowerName(powerType: String?): String = when (powerType) {
        "peek_own" -> "Elf's Peek"
        "spy_opp" -> "Snowglobe Spy"
        "blind_swap" -> "Reindeer Blind Swap"
        "king_swap" -> "Nutcracker Look & Swap"
        else -> ""
    }

    fun getPowerEmoji(powerType: String?): String = when (powerType) {
        "peek_own" -> "🎁"
        "spy_opp" -> "❄️"
        "blind_swap" -> "🎀"
        "king_swap" -> "👑"
        else -> "✨"
    }

    fun getPowerShortBadge(card: PlayingCard?): String? = when (getPowerType(card)) {
        "peek_own" -> "🎁 PEEK"
        "spy_opp" -> "❄️ SPY"
        "blind_swap" -> "🎀 SWAP"
        "king_swap" -> "👑 LOOK+SWAP"
        else -> null
    }

    fun getPowerSummary(powerType: String?): String = when (powerType) {
        "peek_own" -> "Secretly peek at 1 of your own face-down cards."
        "spy_opp" -> "Secretly spy on 1 face-down card in any opponent's hand."
        "blind_swap" -> "Swap 1 of your cards with 1 unlocked opponent's card blindly."
        "king_swap" -> "Peek at 1 of your cards AND 1 opponent's card, then choose Swap or Keep."
        else -> ""
    }

    fun getPowerInstructionText(step: PowerStep?): String = when (step) {
        PowerStep.PEEK_OWN -> "🎁 Elf's Peek (7/8): Tap one of YOUR OWN face-down cards to peek."
        PowerStep.SPY_OPP -> "❄️ Snowglobe Spy (9/10): Tap an OPPONENT'S face-down card to spy!"
        PowerStep.BLIND_OWN -> "🎀 Reindeer Blind Swap (Step 1/2): Tap one of YOUR cards to offer."
        PowerStep.BLIND_OPP -> "🎀 Reindeer Blind Swap (Step 2/2): Tap an unlocked OPPONENT'S card to swap!"
        PowerStep.KING_OWN -> "👑 Nutcracker King (Step 1/3): Tap one of YOUR cards to inspect."
        PowerStep.KING_OPP -> "👑 Nutcracker King (Step 2/3): Now tap an unlocked OPPONENT'S card to inspect."
        PowerStep.KING_DECIDE -> "👑 Nutcracker King (Step 3/3): Compare both cards below — SWAP or KEEP?"
        PowerStep.DONE_PEEK -> "✨ Memorize your revealed card, then tap 'Done Looking' to end your turn."
        null -> "Resolve your festive holiday power card ability."
    }

    fun formatCardShort(card: PlayingCard?): String {
        if (card == null) return ""
        return if (card.joker) "Santa Joker (0)" else "${card.rank}${card.suit}"
    }

    fun getHolidayCardEmblem(card: PlayingCard): String = when {
        card.joker -> "🎅"
        card.rank == "K" -> if (card.isRedSuit) "🎅" else "👑"
        card.rank == "Q" -> "🤶"
        card.rank == "J" -> "🧝"
        card.rank == "A" -> "⭐"
        else -> card.suit
    }

    fun getHolidayRoyalTitle(card: PlayingCard): String? = when {
        card.joker -> "Santa Joker"
        card.rank == "K" && card.isRedSuit -> "Santa King"
        card.rank == "K" -> "Nutcracker"
        card.rank == "Q" -> "Mrs. Claus"
        card.rank == "J" -> "Holiday Elf"
        card.rank == "A" -> "North Star"
        else -> null
    }

    fun ensureDeckHasCards(
        deck: List<PlayingCard>,
        discardPile: List<PlayingCard>
    ): Pair<List<PlayingCard>, List<PlayingCard>> {
        if (deck.isNotEmpty() || discardPile.size <= 1) {
            return deck to discardPile
        }
        val topCard = discardPile.last()
        val reshuffled = discardPile.dropLast(1).shuffled()
        return reshuffled to listOf(topCard)
    }

    fun nextBotPlayer(existingPlayers: List<CameoPlayer>): CameoPlayer {
        val used = existingPlayers.map { it.name }.toSet()
        val name = BOT_NAMES.firstOrNull { it !in used } ?: "HolidayBot_${existingPlayers.size + 1}"
        return CameoPlayer(
            id = "bot_${Random.nextInt(10000, 99999)}",
            name = name,
            avatarUrl = "",
            provider = "bot",
            bot = true,
            cards = emptyList(),
            peekDone = false,
            calledCameo = false
        )
    }

    fun startRound(room: CameoRoom): CameoRoom {
        val numDecks = if (room.players.size >= 5) 2 else 1
        val mutableDeck = createShuffledDeck(numDecks).toMutableList()

        val dealtPlayers = room.players.map { player ->
            val hand = List(4) { mutableDeck.removeAt(mutableDeck.lastIndex) }
            player.copy(
                cards = hand,
                peekDone = player.bot,
                calledCameo = false
            )
        }
        val firstDiscard = mutableDeck.removeAt(mutableDeck.lastIndex)

        return room.copy(
            status = "peek",
            players = dealtPlayers,
            deck = mutableDeck,
            discardPile = listOf(firstDiscard),
            turnIndex = 0,
            turnStep = "draw",
            drawnCard = null,
            drawnFrom = null,
            activePower = null,
            cameoCallerId = null,
            finalTurnsRemaining = 0,
            lastEvent = "Cards dealt! Peek at your bottom 2 cards."
        )
    }

    fun advanceToNextTurn(
        room: CameoRoom,
        players: List<CameoPlayer>,
        deck: List<PlayingCard>,
        discardPile: List<PlayingCard>,
        eventMessage: String
    ): CameoRoom {
        var finalTurns = room.finalTurnsRemaining
        if (!room.cameoCallerId.isNullOrBlank()) {
            finalTurns -= 1
            if (finalTurns <= 0) {
                return room.copy(
                    players = players,
                    deck = deck,
                    discardPile = discardPile,
                    drawnCard = null,
                    drawnFrom = null,
                    activePower = null,
                    turnStep = "draw",
                    status = "finished",
                    finalTurnsRemaining = 0,
                    lastEvent = "Round complete! Revealing all hands..."
                )
            }
        }

        val nextIdx = (room.turnIndex + 1) % players.size
        if (players[nextIdx].id == room.cameoCallerId) {
            return room.copy(
                players = players,
                deck = deck,
                discardPile = discardPile,
                drawnCard = null,
                drawnFrom = null,
                activePower = null,
                turnStep = "draw",
                status = "finished",
                finalTurnsRemaining = 0,
                lastEvent = "Round complete! Revealing all hands..."
            )
        }

        return room.copy(
            players = players,
            deck = deck,
            discardPile = discardPile,
            drawnCard = null,
            drawnFrom = null,
            activePower = null,
            turnIndex = nextIdx,
            turnStep = "draw",
            finalTurnsRemaining = finalTurns.coerceAtLeast(0),
            lastEvent = "$eventMessage Next: ${players[nextIdx].name}.".take(195)
        )
    }

    fun computeBotTurn(room: CameoRoom): CameoRoom? {
        if (room.status != "playing") return null
        val bot = room.players.getOrNull(room.turnIndex) ?: return null
        if (!bot.bot) return null

        val botScore = getHandScore(bot.cards)
        if (room.cameoCallerId.isNullOrBlank() && botScore <= 4 && Random.nextFloat() < 0.45f) {
            val updatedPlayers = room.players.map { p ->
                if (p.id == bot.id) p.copy(calledCameo = true) else p
            }
            val nextIdx = (room.turnIndex + 1) % room.players.size
            return room.copy(
                players = updatedPlayers,
                cameoCallerId = bot.id,
                finalTurnsRemaining = room.players.size - 1,
                turnIndex = nextIdx,
                turnStep = "draw",
                drawnCard = null,
                drawnFrom = null,
                activePower = null,
                lastEvent = "${bot.name} called CAMEO! Final round!".take(195)
            )
        }

        val (ensuredDeck, ensuredDiscard) = ensureDeckHasCards(room.deck, room.discardPile)
        if (ensuredDeck.isEmpty()) return null

        val mutableDeck = ensuredDeck.toMutableList()
        val drawn = mutableDeck.removeAt(mutableDeck.lastIndex)
        val drawnPts = getCardPoints(drawn)

        var highestIdx = 0
        var highestPts = Int.MIN_VALUE
        bot.cards.forEachIndexed { idx, card ->
            val pts = getCardPoints(card)
            if (pts > highestPts) {
                highestPts = pts
                highestIdx = idx
            }
        }

        return if (drawnPts < highestPts && bot.cards.isNotEmpty()) {
            val oldCard = bot.cards[highestIdx]
            val newHand = bot.cards.toMutableList().apply { this[highestIdx] = drawn }
            val updatedPlayers = room.players.map { p ->
                if (p.id == bot.id) p.copy(cards = newHand) else p
            }
            advanceToNextTurn(
                room = room,
                players = updatedPlayers,
                deck = mutableDeck,
                discardPile = ensuredDiscard + oldCard,
                eventMessage = "${bot.name} swapped a card and discarded ${formatCardShort(oldCard)}."
            )
        } else {
            val power = getPowerType(drawn)
            val unlockedOpponents = room.players.filter { it.id != bot.id && !it.calledCameo && it.cards.isNotEmpty() }
            if ((power == "blind_swap" || power == "king_swap") && bot.cards.isNotEmpty() && unlockedOpponents.isNotEmpty() && highestPts >= 7) {
                val targetOpp = unlockedOpponents.random()
                val targetCardIdx = Random.nextInt(targetOpp.cards.size)
                val botOldCard = bot.cards[highestIdx]
                val oppOldCard = targetOpp.cards[targetCardIdx]
                val shouldSwap = power == "blind_swap" || getCardPoints(oppOldCard) < highestPts

                if (shouldSwap) {
                    val botNewHand = bot.cards.toMutableList().apply { this[highestIdx] = oppOldCard }
                    val oppNewHand = targetOpp.cards.toMutableList().apply { this[targetCardIdx] = botOldCard }
                    val swappedPlayers = room.players.map { p ->
                        when (p.id) {
                            bot.id -> p.copy(cards = botNewHand)
                            targetOpp.id -> p.copy(cards = oppNewHand)
                            else -> p
                        }
                    }
                    advanceToNextTurn(
                        room = room,
                        players = swappedPlayers,
                        deck = mutableDeck,
                        discardPile = ensuredDiscard + drawn,
                        eventMessage = "${bot.name} used ${getPowerEmoji(power)} ${formatPowerName(power)} (${formatCardShort(drawn)}) and swapped with ${targetOpp.name}!"
                    )
                } else {
                    advanceToNextTurn(
                        room = room,
                        players = room.players,
                        deck = mutableDeck,
                        discardPile = ensuredDiscard + drawn,
                        eventMessage = "${bot.name} used ${getPowerEmoji(power)} ${formatPowerName(power)} (${formatCardShort(drawn)}) and kept their cards."
                    )
                }
            } else if (power != null) {
                advanceToNextTurn(
                    room = room,
                    players = room.players,
                    deck = mutableDeck,
                    discardPile = ensuredDiscard + drawn,
                    eventMessage = "${bot.name} used ${getPowerEmoji(power)} ${formatPowerName(power)} (${formatCardShort(drawn)})!"
                )
            } else {
                advanceToNextTurn(
                    room = room,
                    players = room.players,
                    deck = mutableDeck,
                    discardPile = ensuredDiscard + drawn,
                    eventMessage = "${bot.name} drew and discarded ${formatCardShort(drawn)}."
                )
            }
        }
    }
}
