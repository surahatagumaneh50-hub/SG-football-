package com.example.data.local

import androidx.compose.ui.unit.LayoutDirection

data class AppStrings(
    val code: String,
    val label: String,
    val isRtl: Boolean = false,
    val tagline: String,
    val navHome: String,
    val navMatches: String,
    val navTournaments: String,
    val navLiveTv: String,
    val navNews: String,
    val navProfile: String,
    val navMore: String,
    val liveNow: String,
    val topLeagues: String,
    val upcomingMatches: String,
    val popularTournaments: String,
    val seeAll: String,
    val watchLive: String,
    val explore: String,
    val createTournament: String,
    val searchHint: String,
    val signInWithGoogle: String,
    val continueAsGuest: String,
    val demoDataBadge: String,
    val latestNews: String,
    val topScorers: String,
    val topAssists: String
)

object LocalizedStrings {
    private val en = AppStrings(
        code = "en", label = "English",
        tagline = "Live. Score. Enjoy.",
        navHome = "Home", navMatches = "Matches", navTournaments = "Tournaments",
        navLiveTv = "Live TV", navNews = "News", navProfile = "Profile", navMore = "More",
        liveNow = "Live Now", topLeagues = "Top Leagues", upcomingMatches = "Upcoming Matches",
        popularTournaments = "Popular Tournaments", seeAll = "See all", watchLive = "Watch Live",
        explore = "Explore", createTournament = "CREATE TOURNAMENT",
        searchHint = "Search teams, players, leagues, news...",
        signInWithGoogle = "Sign in with Google",
        continueAsGuest = "Continue as Guest",
        demoDataBadge = "ORIGINAL",
        latestNews = "Latest News",
        topScorers = "Top Scorers",
        topAssists = "Top Assists"
    )

    private val es = AppStrings(
        code = "es", label = "Español",
        tagline = "Vive. Anota. Disfruta.",
        navHome = "Inicio", navMatches = "Partidos", navTournaments = "Torneos",
        navLiveTv = "TV Vivo", navNews = "Noticias", navProfile = "Perfil", navMore = "Más",
        liveNow = "En Vivo Ahora", topLeagues = "Grandes Ligas", upcomingMatches = "Próximos Partidos",
        popularTournaments = "Torneos Populares", seeAll = "Ver todo", watchLive = "Ver en vivo",
        explore = "Explorar", createTournament = "CREAR TORNEO",
        searchHint = "Buscar equipos, jugadores, ligas...",
        signInWithGoogle = "Iniciar con Google",
        continueAsGuest = "Continuar como invitado",
        demoDataBadge = "ORIGINAL",
        latestNews = "Últimas Noticias",
        topScorers = "Goleadores",
        topAssists = "Asistencias"
    )

    private val fr = AppStrings(
        code = "fr", label = "Français",
        tagline = "Vivez. Marquez. Profitez.",
        navHome = "Accueil", navMatches = "Matchs", navTournaments = "Tournois",
        navLiveTv = "TV Live", navNews = "Actus", navProfile = "Profil", navMore = "Plus",
        liveNow = "En Direct", topLeagues = "Top Ligues", upcomingMatches = "Matchs à Venir",
        popularTournaments = "Tournois Populaires", seeAll = "Tout voir", watchLive = "Regarder",
        explore = "Explorer", createTournament = "CRÉER UN TOURNOI",
        searchHint = "Rechercher équipes, joueurs, ligues...",
        signInWithGoogle = "Continuer avec Google",
        continueAsGuest = "Continuer en invité",
        demoDataBadge = "ORIGINAL",
        latestNews = "Dernières Actus",
        topScorers = "Buteurs",
        topAssists = "Passeurs"
    )

    private val ar = AppStrings(
        code = "ar", label = "العربية", isRtl = true,
        tagline = "بث مباشر. أهداف. متعة.",
        navHome = "الرئيسية", navMatches = "المباريات", navTournaments = "البطولات",
        navLiveTv = "مباشر", navNews = "الأخبار", navProfile = "حسابي", navMore = "المزيد",
        liveNow = "مباشر الآن", topLeagues = "أبرز الدوريات", upcomingMatches = "المباريات القادمة",
        popularTournaments = "البطولات الشائعة", seeAll = "عرض الكل", watchLive = "شاهد مباشر",
        explore = "استكشف", createTournament = "إنشاء بطولة",
        searchHint = "ابحث عن فرق، لاعبين، بطولات...",
        signInWithGoogle = "الدخول عبر Google",
        continueAsGuest = "المتابعة كضيف",
        demoDataBadge = "أصلي",
        latestNews = "آخر الأخبار",
        topScorers = "الهدافون",
        topAssists = "صناع الأهداف"
    )

    private val pt = AppStrings(
        code = "pt", label = "Português",
        tagline = "Viva. Marque. Aproveite.",
        navHome = "Início", navMatches = "Jogos", navTournaments = "Torneios",
        navLiveTv = "TV Ao Vivo", navNews = "Notícias", navProfile = "Perfil", navMore = "Mais",
        liveNow = "Ao Vivo Agora", topLeagues = "Principais Ligas", upcomingMatches = "Próximos Jogos",
        popularTournaments = "Torneios Populares", seeAll = "Ver tudo", watchLive = "Assistir",
        explore = "Explorar", createTournament = "CRIAR TORNEIO",
        searchHint = "Buscar times, jogadores, ligas...",
        signInWithGoogle = "Entrar com Google",
        continueAsGuest = "Continuar como convidado",
        demoDataBadge = "ORIGINAL",
        latestNews = "Últimas Notícias",
        topScorers = "Artilheiros",
        topAssists = "Assistências"
    )

    val all: List<AppStrings> = listOf(en, es, fr, ar, pt)

    fun forCode(code: String): AppStrings =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: en

    fun layoutDirection(code: String): LayoutDirection =
        if (forCode(code).isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
}
