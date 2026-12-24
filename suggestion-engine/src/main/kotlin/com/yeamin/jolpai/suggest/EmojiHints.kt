package com.yeamin.jolpai.suggest

/**
 * Emoji for everyday Bangla and Banglish (Bangla in English letters) words and phrases, so a
 * message like "ami tomake valobashi" or "শুভ জন্মদিন" gets 🥰 or 🎂 even though the English
 * meaning model knows neither. A short hand-made list of the words people actually write with
 * emoji; nothing leaves the phone.
 *
 * [forWords] looks at the last few words of the sentence, newest first, and at the last two
 * together for phrases ("shuvo ratri", "ঈদ মোবারক").
 */
object EmojiHints {

    /** Up to [limit] emoji for the sentence [words] (oldest first), newest words first. */
    fun forWords(words: List<String>, limit: Int = 3): List<String> {
        if (words.isEmpty()) return emptyList()
        val recent = words.takeLast(RECENT).map(::clean)
        val out = LinkedHashSet<String>()
        for (i in recent.indices.reversed()) {
            if (i > 0) PHRASES["${recent[i - 1]} ${recent[i]}"]?.let { out.addAll(it) }
            if (recent.getOrNull(i + 1) in NEGATIONS) continue // "খুশি না": not 😊
            WORDS[recent[i]]?.let { out.addAll(it) }
            if (out.size >= limit) break
        }
        return out.take(limit)
    }

    /** The emoji of the last two words read together, if they are a listed phrase. */
    fun forPhrase(words: List<String>): List<String> =
        if (words.size < 2) emptyList() else PHRASES[words.takeLast(2).joinToString(" ", transform = ::clean)].orEmpty()

    private const val RECENT = 5
    private val NEGATIONS = setOf("না", "নেই", "নাই", "নি", "na", "nei", "nai")

    private fun clean(word: String): String = word.trim().trim('.', ',', '!', '?', '।', ';', ':', '"', '\'').lowercase()

    /** The single Bangla words of the list, for [BanglaEmoji] to find words like them. */
    internal val banglaWords: Map<String, List<String>> get() = WORDS.filterKeys { k -> k.all { it in 'ঀ'..'৿' } }

    internal fun table(vararg rows: String): Map<String, List<String>> {
        val map = HashMap<String, List<String>>()
        for (row in rows) {
            val parts = row.split('=', limit = 2).map { it.trim() }
            val list = parts[1].split(' ').filter { it.isNotEmpty() }
            for (w in parts[0].split(',')) map[w.trim()] = list
        }
        return map
    }

    private val PHRASES: Map<String, List<String>> = table(
        "শুভ রাত্রি,shuvo ratri,shubho ratri,shuvo raat,good night=😴 🌙 🌃",
        "শুভ সকাল,shuvo sokal,shubho sokal,good morning=🌅 ☀️ 🌼",
        "শুভ জন্মদিন,shuvo jonmodin,shubho jonmodin,happy birthday=🎂 🎉 🥳",
        "ঈদ মোবারক,ঈদ মুবারক,eid mubarak,eid mubarok=🌙 🕌 🎉",
        "রমজান মোবারক,ramadan mubarak,ramzan mubarak=🌙 🕌 🤲",
        "মিস করছি,মিস করি,miss korchi,miss kori,miss you=🥺 💔 ❤️",
        "ভালো আছি,valo achi,bhalo achi=😊 👍",
        "ভালো নেই,valo nei,bhalo nei=😔 😢",
        "আসসালামু আলাইকুম,assalamu alaikum,assalamualaikum,assalamu alaykum=🤝 😊 🕌",
    )

    private val WORDS: Map<String, List<String>> = table(
        // Love and feelings
        "ভালোবাসি,ভালবাসি,ভালোবাসা,ভালবাসা,প্রেম,valobashi,bhalobashi,valobasi,bhalobasi,valobasha,bhalobasha,valobasa,prem=❤️ 🥰 😍",
        "মিস,miss=🥺 💔",
        "হাসি,হাসছি,হাহা,হাসতে,hasi,haha,hahaha,hasche,hashi=😂 😄 🤣",
        "কান্না,কাঁদছি,কাঁদি,কাঁদো,kanna,kadchi,kadi,kandchi=😭 😢",
        "খুশি,খুশী,আনন্দ,khushi,anondo,anando=😊 🎉 😄",
        "রাগ,রাগী,রেগে,ragh,rag,rege,ragi=😡 😤",
        "দুঃখ,কষ্ট,dukkho,dukkhito,kosto=😔 😢 💔",
        "ভয়,ভয়ে,bhoy,voy=😨 😱",
        "লজ্জা,লজ্জায়,lojja=😳 🙈",
        "চিন্তা,ভাবছি,chinta,bhabchi=🤔 😟",
        "পাগল,pagol=🤪 😜",
        "সুন্দর,shundor,sundor,sundar=😍 ✨",
        "দারুণ,চমৎকার,দুর্দান্ত,সেরা,darun,chomotkar,durdanto,shera=🔥 👏 😍",
        "ভালো,ভাল,valo,bhalo,bhal,ঠিক,thik,acha,accha,ওকে=👍 😊",
        "অভিনন্দন,সাবাশ,শাবাশ,obhinondon,abhinandan,shabash,sabash=🎉 👏 🥳",
        "জয়,বিজয়,জিতেছি,joy,bijoy,jitechi=🏆 🎉 💪",
        // Greetings and gratitude
        "ধন্যবাদ,শুকরিয়া,dhonnobad,dhonyobad,shukriya=🙏 😊",
        "হাই,হ্যালো,হেলো,hi,hello,hey=👋 😊",
        "বিদায়,টাটা,bidai,tata,bye=👋 😢",
        "সালাম,salam,salaam=🤝 😊",
        "দোয়া,dua,doa=🤲 🙏",
        "আলহামদুলিল্লাহ,alhamdulillah,alhamdulilah=🤲 😊 ❤️",
        "মাশাআল্লাহ,মাশাল্লাহ,mashallah,mashaallah=✨ 🤲 😍",
        "সুবহানাল্লাহ,subhanallah=🤲 ✨",
        "ইনশাআল্লাহ,ইনশাল্লাহ,inshallah=🤲 🙏",
        "আমিন,ameen,amin=🤲 🙏",
        // Celebrations and days
        "জন্মদিন,jonmodin,jonmodine=🎂 🎉 🥳",
        "ঈদ,eid=🌙 🕌 🎉",
        "রমজান,রোজা,ইফতার,ramadan,ramzan,roja,iftar,iftaar=🌙 🕌 🤲",
        "বিয়ে,বিবাহ,বিয়ের,biye,biyer,bibaho=💍 👰 🎉",
        "পূজা,পুজা,puja,pujo=🪔 🙏",
        "বাংলাদেশ,bangladesh=🇧🇩 ❤️",
        "বৈশাখ,boishakh,baishakh=🎉 🌺",
        "উৎসব,utshob,utsab=🎊 🎉",
        // Time and weather
        "সুপ্রভাত,সকাল,shuprobhat,shokal,sokal=🌅 ☀️",
        "রাত,রাত্রি,raat,rat,ratri=🌙 🌃",
        "ঘুম,ঘুমাচ্ছি,ঘুমাব,ঘুমাই,ghum,ghumai,ghumabo,ghumachchi=😴 💤",
        "বৃষ্টি,brishti,bristi=🌧️ ☔",
        "গরম,gorom=🥵 🔥",
        "ঠান্ডা,শীত,thanda=🥶 ❄️",
        "রোদ,রোদে,rod,roud=☀️ 😎",
        "চাঁদ,চাদ,chad,chand=🌙 ✨",
        "সূর্য,সুর্য,shurjo,surjo=☀️",
        "মেঘ,megh=☁️ 🌧️",
        "ঝড়,jhor=🌪️ ⛈️",
        // Food and drink
        "চা,cha=☕",
        "কফি,coffee=☕ 😌",
        "খাবার,খাওয়া,খাচ্ছি,খিদে,khabar,khawa,khabo,khide,khida=🍽️ 😋",
        "ভাত,bhat,vat=🍚",
        "বিরিয়ানি,biryani,biriyani=🍛 😋",
        "পিৎজা,পিজা,pizza=🍕",
        "বার্গার,burger=🍔",
        "আইসক্রিম,icecream=🍦 😋",
        "আম,aam=🥭",
        "মাছ,mach=🐟",
        "মুরগি,মুরগী,murgi=🍗",
        "চকলেট,chocolate,chocolet=🍫 😋",
        "কেক,cake=🎂 🍰",
        "মিষ্টি,mishti,misti=🍬 😋",
        // Places, things, activities
        "বাড়ি,বাসা,bari,basa=🏠",
        "স্কুল,school=🏫 📚",
        "কলেজ,ভার্সিটি,college,university,varsity=🎓 📚",
        "পরীক্ষা,porikkha,pariksha,exam=📝 😰",
        "বই,পড়া,পড়ছি,boi,pora,porchi=📚 📖",
        "অফিস,office=💼",
        "কাজ,kaj,kaaj=💼 💪",
        "টাকা,taka=💰",
        "গাড়ি,gari=🚗",
        "বাস,bus=🚌",
        "ট্রেন,train=🚆",
        "ফোন,ফোনে,phone=📱",
        "কল,call=📞",
        "গান,গাইছি,gan,gaan=🎵 🎶",
        "নাচ,nach,naach=💃 🎶",
        "ক্রিকেট,cricket=🏏",
        "ফুটবল,football=⚽",
        "খেলা,খেলছি,khela,khelchi=⚽ 🎮",
        "ঘুরতে,ঘুরছি,ghurte,ghurchi,ghurbo=🧳 😎",
        "ছবি,ফটো,chobi,photo=📸",
        "ফুল,phool,phul,ful=🌹 💐",
        "গোলাপ,golap=🌹",
        "গাছ,gach=🌳",
        "নদী,nodi=🌊",
        "সমুদ্র,সাগর,shomudro,shagor,sagor=🌊 🏖️",
        // People
        "বন্ধু,দোস্ত,বন্ধুরা,bondhu,dost,bondhura=🤝 👫",
        "মা,আম্মু,ma,ammu,amma=❤️ 👩",
        "বাবা,আব্বু,baba,abbu=❤️ 👨",
        "ভাই,vai,bhai=🤗",
        "বোন,আপু,bon,apu,apa=🤗",
        // Health
        "অসুস্থ,জ্বর,osustho,jor,jwor=🤒",
        "ব্যথা,betha,byatha=🤕",
        "ডাক্তার,doctor=🧑‍⚕️",
    )
}
