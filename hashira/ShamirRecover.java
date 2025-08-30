import java.io.*;
import java.math.BigInteger;
import java.util.*;
import java.util.regex.*;

// Simple Rational class for exact arithmetic
class Rational {
    BigInteger num;
    BigInteger den;

    Rational(BigInteger n, BigInteger d) {
        if (d.signum() == 0) throw new ArithmeticException("Denominator 0");
        if (d.signum() < 0) {
            n = n.negate();
            d = d.negate();
        }
        BigInteger g = n.gcd(d);
        num = n.divide(g);
        den = d.divide(g);
    }

    Rational add(Rational other) {
        BigInteger n = num.multiply(other.den).add(other.num.multiply(den));
        BigInteger d = den.multiply(other.den);
        return new Rational(n, d);
    }

    Rational mul(Rational other) {
        return new Rational(num.multiply(other.num), den.multiply(other.den));
    }

    Rational div(Rational other) {
        return new Rational(num.multiply(other.den), den.multiply(other.num));
    }

    boolean isInteger() {
        return den.equals(BigInteger.ONE);
    }

    BigInteger toBigInteger() {
        if (!isInteger()) throw new ArithmeticException("Not integer");
        return num;
    }
}

class Share {
    BigInteger x;
    BigInteger y;

    Share(BigInteger x, BigInteger y) {
        this.x = x;
        this.y = y;
    }
}

public class ShamirRecover {

    // Evaluate polynomial at x using Lagrange interpolation
    public static Rational interpolateAt(List<Share> shares, BigInteger xEval) {
        int k = shares.size();
        Rational res = new Rational(BigInteger.ZERO, BigInteger.ONE);

        for (int i = 0; i < k; i++) {
            Share si = shares.get(i);
            Rational term = new Rational(si.y, BigInteger.ONE);

            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                Share sj = shares.get(j);
                BigInteger num = xEval.subtract(sj.x);
                BigInteger den = si.x.subtract(sj.x);
                term = term.mul(new Rational(num, den));
            }
            res = res.add(term);
        }
        return res;
    }

    public static void main(String[] args) throws Exception {
        // Read all input
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);

        String json = sb.toString();

        // Extract n and k
        Matcher mNK = Pattern.compile("\"n\"\\s*:\\s*(\\d+).?\"k\"\\s:\\s*(\\d+)").matcher(json);
        if (!mNK.find()) throw new RuntimeException("n,k not found");
        int n = Integer.parseInt(mNK.group(1));
        int k = Integer.parseInt(mNK.group(2));

        // Extract shares
        Pattern pShare = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\",\\s*\"value\"\\s*:\\s*\"([0-9A-Fa-f]+)\"");
        Matcher ms = pShare.matcher(json);

        List<Share> shares = new ArrayList<>();
        while (ms.find()) {
            BigInteger x = new BigInteger(ms.group(1));
            int base = Integer.parseInt(ms.group(2));
            BigInteger y = new BigInteger(ms.group(3), base);
            shares.add(new Share(x, y));
        }

        // Try all combinations of k shares
        int[] idx = new int[k];
        for (int i = 0; i < k; i++) idx[i] = i;

        boolean found = false;
        BigInteger secret = null;
        Share wrong = null;

        while (true) {
            List<Share> subset = new ArrayList<>();
            for (int i : idx) subset.add(shares.get(i));

            Rational f0 = interpolateAt(subset, BigInteger.ZERO);
            if (f0.isInteger()) {
                BigInteger sec = f0.toBigInteger();
                int mismatches = 0;
                Share bad = null;

                for (Share s : shares) {
                    Rational val = interpolateAt(subset, s.x);
                    if (!val.isInteger() || !val.toBigInteger().equals(s.y)) {
                        mismatches++;
                        bad = s;
                    }
                }

                if (mismatches == 1) {
                    found = true;
                    secret = sec;
                    wrong = bad;
                    break;
                }
            }

            // Next combination
            int pos = k - 1;
            while (pos >= 0 && idx[pos] == n - k + pos) pos--;
            if (pos < 0) break;
            idx[pos]++;
            for (int j = pos + 1; j < k; j++) idx[j] = idx[j - 1] + 1;
        }

        if (found) {
            System.out.println("Secret: " + secret);
            System.out.println("Wrong Share: (x=" + wrong.x + ", y=" + wrong.y + ")");
        } else {
            System.out.println("Could not uniquely identify secret or wrong share.");
        }
    }
}