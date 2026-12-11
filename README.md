# ♟️ QuantumKnight

An original Java chess engine using 64-bit bitboards and packed integer moves.

## Current implementation

- Bitboards and precomputed knight, king and pawn attacks; ray-based sliding attacks.
- Legal move generation, castling, en passant, four promotion choices, FEN and reversible board updates.
- Iterative deepening, alpha-beta negamax, quiescence, principal variation search, late move reductions, Zobrist hashing, transposition table, killer/history move ordering.
- Tapered handcrafted evaluation: material, piece placement, mobility and pawn structure.
- Basic UCI interface with depth, movetime, clock allocation and stop support.

## Build and run (JDK 17+)

```sh
mkdir -p out
javac -d out src/engine/*.java
java -cp out engine.Main
```

Use the engine command above in a UCI-compatible GUI. For a terminal smoke test, enter `uci`, `isready`, `position startpos`, `go depth 5`, and `quit` after the engine replies.

## Regression tests

```sh
java -cp out engine.EngineTest
```

Perft checks cover start position, Kiwipete and an endgame position through depth four. Additional checks cover reversibility, en passant, promotion, mate, stalemate and interruption.

## Remaining work

2100+ Elo is a **target**, not a measured rating. Run controlled engine matches to establish strength, then tune and optimize based on results. Further work includes full game-history repetition adjudication, broader UCI support, deeper perft coverage and performance profiling.

Original project and architecture by Sanjay Kumar; AI-assisted implementation and testing.
