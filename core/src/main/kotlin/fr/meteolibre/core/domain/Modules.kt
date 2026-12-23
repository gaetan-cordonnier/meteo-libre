package fr.meteolibre.core.domain

/** Ce que l'application peut montrer pour un lieu. Le pays vient du lieu, pas de la langue du téléphone. */
data class Modules(
    /** Vigilance, forêts et eau : services français, métropole seulement. */
    val servicesFrancais: Boolean,
    val pluieDansLHeure: Boolean,
    /** Alertes des services météo européens, hors de France. */
    val meteoalarm: Boolean,
)

/** Pays couverts par meteoalarm.org, hors France. */
private val PAYS_METEOALARM = setOf(
    "AD", "AT", "BA", "BE", "BG", "CH", "CY", "CZ", "DE", "DK", "EE", "ES", "FI", "GB", "GR", "HR", "HU", "IE", "IS",
    "IT", "LT", "LU", "LV", "MD", "ME", "MK", "MT", "NL", "NO", "PL", "PT", "RO", "RS", "SE", "SI", "SK", "UA",
)

fun modules(lieu: Lieu) = Modules(
    servicesFrancais = lieu.pays == "FR" && lieu.departement?.startsWith("97") != true,
    pluieDansLHeure = pluieAffichable(lieu),
    meteoalarm = lieu.pays in PAYS_METEOALARM,
)
