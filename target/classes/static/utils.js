// Kleine hulpfuncties die patient.js en persoon.js gebruiken.

function legeTekstNaarNull(waarde) {
    return waarde === "" || waarde === undefined ? null : waarde
}

function naarGetalOfNull(waarde) {
    const getal = parseInt(waarde)
    return isNaN(getal) ? null : getal
}

function haalParameterUitURL(naam) {
    return new URLSearchParams(window.location.search).get(naam)
}

// Toont een Bootstrap-melding in het element met het opgegeven id.
// soort: "success" (groen), "danger" (rood), "warning" (geel), ...
function toonMelding(elementId, bericht, soort) {
    const element = document.getElementById(elementId)
    if (!element) {
        console.log(bericht)
        return
    }
    element.innerHTML =
        '<div class="alert alert-' + soort + ' alert-dismissible" role="alert">' +
        bericht +
        '<button type="button" class="btn-close" data-bs-dismiss="alert"></button>' +
        '</div>'
}
