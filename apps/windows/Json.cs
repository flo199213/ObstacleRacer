// Minimaler JSON-Leser (Objekt → Dictionary, Array → List, Zahl → double) – gleiche Logik wie Android (Json.java).
using System;
using System.Collections.Generic;
using System.Globalization;
using System.Text;

namespace ObstacleRacer
{
    public static class Json
    {
        public static object Parse(string s)
        {
            int i = 0;
            Ws(s, ref i);
            var v = Value(s, ref i);
            Ws(s, ref i);
            if (i != s.Length) throw new FormatException("JSON: Zeichen nach Ende");
            return v;
        }

        public static string Quote(string v)
        {
            if (v == null) return "null";
            var b = new StringBuilder("\"");
            foreach (char c in v)
            {
                switch (c)
                {
                    case '"': b.Append("\\\""); break;
                    case '\\': b.Append("\\\\"); break;
                    case '\n': b.Append("\\n"); break;
                    case '\r': b.Append("\\r"); break;
                    case '\t': b.Append("\\t"); break;
                    default:
                        if (c < 0x20 || c == '\u2028' || c == '\u2029' || c == '<') b.Append("\\u").Append(((int)c).ToString("x4"));
                        else b.Append(c);
                        break;
                }
            }
            return b.Append('"').ToString();
        }

        static void Ws(string s, ref int i) { while (i < s.Length && char.IsWhiteSpace(s[i])) i++; }
        static char Peek(string s, int i) { if (i >= s.Length) throw new FormatException("JSON: Ende"); return s[i]; }

        static object Value(string s, ref int i)
        {
            char c = Peek(s, i);
            if (c == '{')
            {
                var m = new Dictionary<string, object>(); i++; Ws(s, ref i);
                if (Peek(s, i) == '}') { i++; return m; }
                while (true)
                {
                    Ws(s, ref i);
                    if (Peek(s, i) != '"') throw new FormatException("JSON: Schlüssel erwartet");
                    var k = Str(s, ref i); Ws(s, ref i);
                    if (Peek(s, i) != ':') throw new FormatException("JSON: : erwartet");
                    i++; Ws(s, ref i);
                    m[k] = Value(s, ref i); Ws(s, ref i);
                    char e = Peek(s, i); i++;
                    if (e == '}') return m;
                    if (e != ',') throw new FormatException("JSON: , oder } erwartet");
                }
            }
            if (c == '[')
            {
                var l = new List<object>(); i++; Ws(s, ref i);
                if (Peek(s, i) == ']') { i++; return l; }
                while (true)
                {
                    Ws(s, ref i); l.Add(Value(s, ref i)); Ws(s, ref i);
                    char e = Peek(s, i); i++;
                    if (e == ']') return l;
                    if (e != ',') throw new FormatException("JSON: , oder ] erwartet");
                }
            }
            if (c == '"') return Str(s, ref i);
            if (string.CompareOrdinal(s, i, "true", 0, 4) == 0) { i += 4; return true; }
            if (string.CompareOrdinal(s, i, "false", 0, 5) == 0) { i += 5; return false; }
            if (string.CompareOrdinal(s, i, "null", 0, 4) == 0) { i += 4; return null; }
            int a = i;
            while (i < s.Length && "+-0123456789.eE".IndexOf(s[i]) >= 0) i++;
            if (a == i) throw new FormatException("JSON: Wert erwartet");
            return double.Parse(s.Substring(a, i - a), CultureInfo.InvariantCulture);
        }

        static string Str(string s, ref int i)
        {
            var b = new StringBuilder(); i++;
            while (true)
            {
                char c = Peek(s, i); i++;
                if (c == '"') return b.ToString();
                if (c != '\\') { b.Append(c); continue; }
                char e = Peek(s, i); i++;
                switch (e)
                {
                    case 'n': b.Append('\n'); break;
                    case 't': b.Append('\t'); break;
                    case 'r': b.Append('\r'); break;
                    case 'b': b.Append('\b'); break;
                    case 'f': b.Append('\f'); break;
                    case 'u': b.Append((char)Convert.ToInt32(s.Substring(i, 4), 16)); i += 4; break;
                    default: b.Append(e); break;
                }
            }
        }
    }
}
