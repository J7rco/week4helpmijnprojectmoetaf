
const CODELIJSTEN = {
    inputGeslacht: {
        "M": "Man",
        "F": "Vrouw",
        "X": "Anders"
    },
    WoningTypeCodelijst: {
        "BOVENW": "Bovenwoning",
        "BENEDENW": "Benedenwoning",
        "EENGEZW": "Eengezinswoning",
        "FLATW": "Appartement of flatwoning",
        "AANLW": "Aanleunwoning",
        "WOONB": "Woonboot",
        "WOONW": "Woonwagen",
        "AWBZIN": "Instelling AWBZ",
        "WLZIN": "Instelling WLZ",
        "ZVWIN": "Instelling ZVW",
        "WMOIN": "Instelling WMO",
        "AZC": "Asielzoekers-centrum",
        "DAKLOO": "Dakloos",
        "OTH": "Anders"
    },
    WoonOmstandigheidCodelijst: {
        "160708008": "Huis bevat trap",
        "609241003": "Woont in appartement met lift",
        "715758005": "Toegang tot woning via trap",
        "424948003": "Ingang van woning geblokkeerd",
        "423155007": "Huis bevat structurele belemmering voor verplaatsing",
        "424661000": "Rommelige leefruimte",
        "424415008": "Vieze leefomstandigheden",
        "224152001": "Houdt huisdieren",
        "423527000": "Vloerbedekking onveilig"
    },
    WoningAanpassingCodelijst: {
        "467158009": "Badstoel en/of douchestoel",
        "465153004": "Traplift",
        "465302005": "Aangepast toilet",
        "705401004": "Aangepast bed",
        "705390009": "Woningaanpassing",
        "360303004": "Wandbeugel"
    }
}

// Vult één <select> met een lege keuze + de opties uit de codelijst
function vulSelect(select, opties) {
    select.innerHTML = ""
    select.add(new Option(select.dataset.placeholder || "Maak een keuze", ""))
    select.options[0].disabled = true
    select.options[0].hidden = true
    select.options[0].selected = true
    for (const [waarde, tekst] of Object.entries(opties)) {
        select.add(new Option(tekst, waarde))
    }
}

// Laadt patientformulier.html in een <form> en roept daarna callback aan
function laadPatientFormulier(formSelector, callback) {
    $(formSelector).load("/html/patientformulier.html", function (response, status) {
        if (status === "error") {
            console.error("patientformulier.html kon niet worden geladen")
            return
        }
        for (const [id, opties] of Object.entries(CODELIJSTEN)) {
            const select = this.querySelector("#" + id)
            if (select) vulSelect(select, opties)
        }
        if (typeof callback === "function") callback()
    })
}
