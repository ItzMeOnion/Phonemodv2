package com.example.phone;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Full chess: legal move generation (check, checkmate, stalemate, castling, en passant,
 * promotion) and an alpha-beta bot whose strength is set by botElo (400-2400).
 * You play white (bottom). Tap a piece, then a highlighted square.
 * Promotion always promotes to a queen for you.
 */
public class Chess {

    // ---- ELO, adjustable from Settings ----
    public static final int MIN_ELO = 400, MAX_ELO = 2400, ELO_STEP = 100;
    public static int botElo = 1200;

    public static void changeElo(int delta) {
        botElo = Math.max(MIN_ELO, Math.min(MAX_ELO, botElo + delta));
    }

    // ---- piece codes: type 1..6 (P N B R Q K); white = positive, black = negative, empty = 0 ----
    private static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
    private static final int[] VAL = {0, 100, 320, 330, 500, 900, 20000};
    private static final int MATE = 100000, INF = 1000000;
    private static final int CELL = 24;

    private static final int[][] KN = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
    private static final int[][] KG = {{-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}};
    private static final int[][] DIAG = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    private static final int[][] ORTH = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    static final class Move {
        final int from, to, promo;
        final boolean ep, castle;
        Move(int from, int to, int promo, boolean ep, boolean castle) {
            this.from = from; this.to = to; this.promo = promo; this.ep = ep; this.castle = castle;
        }
    }

    static final class State {
        int[] b = new int[64];       // index = row*8 + col, row 0 = rank 8 (black back rank)
        boolean white = true;        // side to move
        boolean wK = true, wQ = true, bK = true, bQ = true; // castling rights
        int ep = -1;                 // en passant target square, or -1
        State copy() {
            State s = new State();
            s.b = b.clone(); s.white = white;
            s.wK = wK; s.wQ = wQ; s.bK = bK; s.bQ = bQ; s.ep = ep;
            return s;
        }
    }

    private State st = new State();
    private int selected = -1;
    private List<Move> targets = new ArrayList<>();
    private int lastFrom = -1, lastTo = -1;
    private String status = "Your move";
    private boolean over = false;
    private long botAt = 0;
    private final Random rng = new Random();

    public Chess() { reset(); }

    public void reset() {
        st = new State();
        String[] rows = {"rnbqkbnr", "pppppppp", "........", "........", "........", "........", "PPPPPPPP", "RNBQKBNR"};
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) st.b[r * 8 + c] = code(rows[r].charAt(c));
        }
        selected = -1; targets = new ArrayList<>();
        lastFrom = lastTo = -1;
        over = false;
        status = "Your move";
    }

    private static int code(char ch) {
        if (ch == '.') return 0;
        int t = switch (Character.toLowerCase(ch)) {
            case 'p' -> P; case 'n' -> N; case 'b' -> B; case 'r' -> R; case 'q' -> Q; default -> K;
        };
        return Character.isUpperCase(ch) ? t : -t;
    }

    private static char glyph(int p) {
        char[] g = {'?', 'P', 'N', 'B', 'R', 'Q', 'K'};
        char ch = g[Math.abs(p)];
        return p > 0 ? ch : Character.toLowerCase(ch);
    }

    // =====================================================================
    // Drawing
    // =====================================================================

    /** Board origin relative to the content area. */
    private static int ox(int w) { return (w - 8 * CELL) / 2; }
    private static final int OY = 20;

    public void draw(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, long now) {
        ctx.fill(x, y, x + w, y + 14, 0x66000000);
        ctx.drawText(tr, "< Chess   Bot " + botElo, x + 4, y + 3, 0xFFFFFFFF, false);

        int ox = x + ox(w), oy = y + OY;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                int sq = r * 8 + c;
                boolean light = (r + c) % 2 == 0;
                int col = light ? 0xFFEBD9B4 : 0xFFA9744C;
                if (sq == lastFrom || sq == lastTo) col = light ? 0xFFF6F669 : 0xFFBACA2B;
                if (sq == selected) col = 0xFFF6F669;
                int px = ox + c * CELL, py = oy + r * CELL;
                ctx.fill(px, py, px + CELL, py + CELL, col);
                for (Move m : targets) {
                    if (m.to == sq) {
                        boolean capture = st.b[sq] != 0 || m.ep;
                        if (capture) ctx.fill(px + 1, py + 1, px + CELL - 1, py + CELL - 1, 0x66D32F2F);
                        else ctx.fill(px + CELL / 2 - 3, py + CELL / 2 - 3, px + CELL / 2 + 3, py + CELL / 2 + 3, 0x9900C853);
                        break;
                    }
                }
                int p = st.b[sq];
                if (p != 0) Icons.piece(ctx, glyph(p), px, py, CELL, p > 0);
            }
        }

        // bot moves when its think-time has passed
        if (!over && !st.white && now >= botAt) botMove();

        int by = oy + 8 * CELL + 4;
        ctx.drawCenteredTextWithShadow(tr, status, x + w / 2, by, 0xFFFFFFFF);
        // new game button
        ctx.fill(x + w / 2 - 40, by + 12, x + w / 2 + 40, by + 26, 0xFF424242);
        ctx.drawCenteredTextWithShadow(tr, "New game", x + w / 2, by + 16, 0xFFFFFFFF);
    }

    // =====================================================================
    // Human input
    // =====================================================================

    /** px, py relative to the content area; w = content width. */
    public void click(double px, double py, int w) {
        int bx = ox(w), by = OY + 8 * CELL + 4;
        // new game button
        if (px >= w / 2 - 40 && px < w / 2 + 40 && py >= by + 12 && py < by + 26) {
            reset();
            return;
        }
        if (px < bx || py < OY) return;
        int c = (int) ((px - bx) / CELL), r = (int) ((py - OY) / CELL);
        if (c < 0 || c > 7 || r < 0 || r > 7) return;
        if (over || !st.white) return;

        int sq = r * 8 + c;
        for (Move m : targets) {
            if (m.to == sq) {
                Move chosen = m;
                for (Move mm : targets) if (mm.to == sq && mm.promo == Q) chosen = mm; // auto-queen
                playMove(chosen);
                return;
            }
        }
        int p = st.b[sq];
        if (p > 0) {
            selected = sq;
            targets = legalFrom(st, sq);
        } else {
            selected = -1;
            targets = new ArrayList<>();
        }
    }

    private void playMove(Move m) {
        st = apply(st, m);
        lastFrom = m.from; lastTo = m.to;
        selected = -1; targets = new ArrayList<>();
        updateStatus();
        if (!over) {
            status = "Bot thinking...";
            botAt = System.currentTimeMillis() + 400;
        }
    }

    // =====================================================================
    // Bot
    // =====================================================================

    private void botMove() {
        Move m = chooseBotMove();
        if (m == null) { updateStatus(); return; }
        st = apply(st, m);
        lastFrom = m.from; lastTo = m.to;
        updateStatus();
    }

    private Move chooseBotMove() {
        List<Move> moves = legal(st);
        if (moves.isEmpty()) return null;
        // weaker bots sometimes just play a random legal move
        if (rng.nextDouble() < blunderChance()) return moves.get(rng.nextInt(moves.size()));
        Collections.shuffle(moves, rng);
        int depth = searchDepth();
        Move best = moves.get(0);
        int alpha = -INF;
        for (Move m : moves) {
            int v = -search(apply(st, m), depth - 1, -INF, -alpha, 1);
            if (v > alpha) { alpha = v; best = m; }
        }
        return best;
    }

    private static int searchDepth() {
        if (botElo < 1000) return 1;
        if (botElo < 1600) return 2;
        return 3;
    }

    private static double blunderChance() {
        if (botElo < 800) return 0.30;
        if (botElo < 1000) return 0.15;
        if (botElo < 1300) return 0.06;
        if (botElo < 1700) return 0.02;
        return 0.0;
    }

    private static int search(State s, int depth, int alpha, int beta, int ply) {
        if (depth <= 0) return quiesce(s, alpha, beta);
        List<Move> moves = legal(s);
        if (moves.isEmpty()) return inCheck(s, s.white) ? -MATE + ply : 0;
        for (Move m : moves) {
            int v = -search(apply(s, m), depth - 1, -beta, -alpha, ply + 1);
            if (v > alpha) {
                alpha = v;
                if (alpha >= beta) break;
            }
        }
        return alpha;
    }

    private static int quiesce(State s, int alpha, int beta) {
        int stand = s.white ? eval(s) : -eval(s);
        if (stand >= beta) return stand;
        if (stand > alpha) alpha = stand;
        for (Move m : pseudo(s)) {
            boolean capture = m.ep || s.b[m.to] != 0 || m.promo != 0;
            if (!capture) continue;
            State n = apply(s, m);
            if (inCheck(n, s.white)) continue;
            int v = -quiesce(n, -beta, -alpha);
            if (v >= beta) return v;
            if (v > alpha) alpha = v;
        }
        return alpha;
    }

    /** Material plus a small centre bonus, from white's point of view. */
    private static int eval(State s) {
        int v = 0;
        for (int sq = 0; sq < 64; sq++) {
            int p = s.b[sq];
            if (p == 0) continue;
            int t = Math.abs(p), r = sq / 8, c = sq % 8;
            int centre = 7 - (Math.abs(2 * r - 7) + Math.abs(2 * c - 7)) / 2;
            int val = VAL[t];
            if (t == N || t == B) val += centre * 4;
            else if (t == P) val += centre * 2;
            v += p > 0 ? val : -val;
        }
        return v;
    }

    private void updateStatus() {
        boolean mover = st.white;
        boolean hasMove = !legal(st).isEmpty();
        boolean check = inCheck(st, mover);
        if (!hasMove) {
            over = true;
            if (check) status = mover ? "Checkmate - bot wins" : "Checkmate - you win!";
            else status = "Stalemate - draw";
            return;
        }
        over = false;
        if (check) status = "Check!";
        else status = mover ? "Your move" : "Bot thinking...";
        if (!mover && !check) botAt = System.currentTimeMillis() + 400;
        if (!mover && check) botAt = System.currentTimeMillis() + 400;
    }

    // =====================================================================
    // Rules: move generation, legality, applying moves
    // =====================================================================

    private static boolean inB(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

    static List<Move> legal(State s) {
        List<Move> res = new ArrayList<>(40);
        for (Move m : pseudo(s)) {
            State n = apply(s, m);
            if (!inCheck(n, s.white)) res.add(m);
        }
        return res;
    }

    private static List<Move> legalFrom(State s, int sq) {
        List<Move> res = new ArrayList<>();
        for (Move m : legal(s)) if (m.from == sq) res.add(m);
        return res;
    }

    private static List<Move> pseudo(State s) {
        List<Move> out = new ArrayList<>(40);
        boolean w = s.white;
        for (int sq = 0; sq < 64; sq++) {
            int p = s.b[sq];
            if (p == 0 || (p > 0) != w) continue;
            int t = Math.abs(p), r = sq / 8, c = sq % 8;
            switch (t) {
                case P -> {
                    int dir = w ? -1 : 1, startR = w ? 6 : 1, lastR = w ? 0 : 7;
                    int r1 = r + dir;
                    if (inB(r1, c) && s.b[r1 * 8 + c] == 0) {
                        addPawn(out, sq, r1 * 8 + c, r1 == lastR);
                        int r2 = r + 2 * dir;
                        if (r == startR && s.b[r2 * 8 + c] == 0) out.add(new Move(sq, r2 * 8 + c, 0, false, false));
                    }
                    for (int dc : new int[]{-1, 1}) {
                        int c2 = c + dc;
                        if (!inB(r1, c2)) continue;
                        int to = r1 * 8 + c2, tp = s.b[to];
                        if (tp != 0 && (tp > 0) != w) addPawn(out, sq, to, r1 == lastR);
                        else if (to == s.ep) out.add(new Move(sq, to, 0, true, false));
                    }
                }
                case N -> step(out, s, sq, KN, w);
                case K -> { step(out, s, sq, KG, w); castles(out, s, sq, w); }
                case B -> slide(out, s, sq, DIAG, w);
                case R -> slide(out, s, sq, ORTH, w);
                case Q -> { slide(out, s, sq, DIAG, w); slide(out, s, sq, ORTH, w); }
            }
        }
        return out;
    }

    private static void addPawn(List<Move> out, int from, int to, boolean promotes) {
        if (promotes) {
            out.add(new Move(from, to, Q, false, false));
            out.add(new Move(from, to, R, false, false));
            out.add(new Move(from, to, B, false, false));
            out.add(new Move(from, to, N, false, false));
        } else {
            out.add(new Move(from, to, 0, false, false));
        }
    }

    private static void step(List<Move> out, State s, int sq, int[][] d, boolean w) {
        int r = sq / 8, c = sq % 8;
        for (int[] o : d) {
            int rr = r + o[0], cc = c + o[1];
            if (!inB(rr, cc)) continue;
            int to = rr * 8 + cc, tp = s.b[to];
            if (tp == 0 || (tp > 0) != w) out.add(new Move(sq, to, 0, false, false));
        }
    }

    private static void slide(List<Move> out, State s, int sq, int[][] d, boolean w) {
        int r = sq / 8, c = sq % 8;
        for (int[] o : d) {
            int rr = r + o[0], cc = c + o[1];
            while (inB(rr, cc)) {
                int to = rr * 8 + cc, tp = s.b[to];
                if (tp == 0) {
                    out.add(new Move(sq, to, 0, false, false));
                } else {
                    if ((tp > 0) != w) out.add(new Move(sq, to, 0, false, false));
                    break;
                }
                rr += o[0]; cc += o[1];
            }
        }
    }

    private static void castles(List<Move> out, State s, int sq, boolean w) {
        int home = w ? 60 : 4;
        if (sq != home || attacked(s, home, !w)) return;
        int rook = w ? R : -R;
        boolean ks = w ? s.wK : s.bK, qs = w ? s.wQ : s.bQ;
        if (ks && s.b[home + 1] == 0 && s.b[home + 2] == 0 && s.b[home + 3] == rook
                && !attacked(s, home + 1, !w) && !attacked(s, home + 2, !w)) {
            out.add(new Move(sq, home + 2, 0, false, true));
        }
        if (qs && s.b[home - 1] == 0 && s.b[home - 2] == 0 && s.b[home - 3] == 0 && s.b[home - 4] == rook
                && !attacked(s, home - 1, !w) && !attacked(s, home - 2, !w)) {
            out.add(new Move(sq, home - 2, 0, false, true));
        }
    }

    /** Is square sq attacked by any piece of the given colour? */
    static boolean attacked(State s, int sq, boolean byWhite) {
        int r = sq / 8, c = sq % 8, mul = byWhite ? 1 : -1;
        int pr = byWhite ? r + 1 : r - 1; // a pawn attacking sq sits one row behind it
        for (int dc : new int[]{-1, 1}) {
            if (inB(pr, c + dc) && s.b[pr * 8 + c + dc] == P * mul) return true;
        }
        for (int[] o : KN) {
            int rr = r + o[0], cc = c + o[1];
            if (inB(rr, cc) && s.b[rr * 8 + cc] == N * mul) return true;
        }
        for (int[] o : KG) {
            int rr = r + o[0], cc = c + o[1];
            if (inB(rr, cc) && s.b[rr * 8 + cc] == K * mul) return true;
        }
        for (int[] o : DIAG) if (rayHits(s, r, c, o, mul, B)) return true;
        for (int[] o : ORTH) if (rayHits(s, r, c, o, mul, R)) return true;
        return false;
    }

    private static boolean rayHits(State s, int r, int c, int[] o, int mul, int slider) {
        int rr = r + o[0], cc = c + o[1];
        while (inB(rr, cc)) {
            int p = s.b[rr * 8 + cc];
            if (p != 0) return p == slider * mul || p == Q * mul;
            rr += o[0]; cc += o[1];
        }
        return false;
    }

    static boolean inCheck(State s, boolean white) {
        int king = K * (white ? 1 : -1), k = -1;
        for (int sq = 0; sq < 64; sq++) if (s.b[sq] == king) { k = sq; break; }
        return k < 0 || attacked(s, k, !white);
    }

    /** Returns the position after the move. Does not check legality. */
    static State apply(State s, Move m) {
        State n = s.copy();
        int p = n.b[m.from], t = Math.abs(p);
        int side = s.white ? 1 : -1;
        n.b[m.to] = p;
        n.b[m.from] = 0;
        if (m.ep) n.b[m.to + (s.white ? 8 : -8)] = 0;          // remove the passed pawn
        if (m.promo != 0) n.b[m.to] = m.promo * side;
        if (m.castle) {
            if (m.to == 62) { n.b[61] = n.b[63]; n.b[63] = 0; }
            else if (m.to == 58) { n.b[59] = n.b[56]; n.b[56] = 0; }
            else if (m.to == 6) { n.b[5] = n.b[7]; n.b[7] = 0; }
            else if (m.to == 2) { n.b[3] = n.b[0]; n.b[0] = 0; }
        }
        n.ep = (t == P && Math.abs(m.to - m.from) == 16) ? (m.from + m.to) / 2 : -1;
        if (m.from == 60 || m.from == 63 || m.to == 63) n.wK = false;
        if (m.from == 60 || m.from == 56 || m.to == 56) n.wQ = false;
        if (m.from == 4 || m.from == 7 || m.to == 7) n.bK = false;
        if (m.from == 4 || m.from == 0 || m.to == 0) n.bQ = false;
        n.white = !s.white;
        return n;
    }
}
