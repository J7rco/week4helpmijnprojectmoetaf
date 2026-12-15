// Inloggen, zoals in het project van de docent.
// Het wachtwoord wordt in de browser eerst gehasht (SHA-256): nooit een onversleuteld wachtwoord versturen!
// De server (LoginController.java) controleert het en onthoudt in de SESSIE wie er ingelogd is.

function submitLogin(){
    const encoder = new TextEncoder()
    const encodedText = encoder.encode(document.getElementById("ww-input").value)
    const emailadres = document.getElementById("email-input").value

    window.crypto.subtle.digest("SHA-256", encodedText) // hash
        .then(wachtwoord => sendLogin(emailadres, wachtwoord)) // naar de server
        .then(data => {
            processPersoonID(data)
        })
        .catch(function(){ // fout e-mailadres/wachtwoord (of server niet bereikbaar)
            document.getElementById("login-invalid").style.visibility = "visible"
            document.getElementById("ww-input").value = ""
        })
}

function sendLogin(emailadres, wachtwoord){
    return $.ajax("/login/get", {
        data: JSON.stringify({
            "emailadres": emailadres,
            "wachtwoord": hashNaarTekst(wachtwoord)
        }),
        contentType: "application/json",
        dataType: 'json',
        type: "POST"
    })
}

function processPersoonID(data){
    const persoonID = data.login[0].persoonid
    // zoals bij de docent; de server bewaart het ook in de sessie (en die is leidend)
    sessionStorage.setItem("persoonID", persoonID)
    sessionStorage.setItem("artsID", persoonID)
    window.location.href = "/home"
}

// Zet de uitkomst van SHA-256 om naar tekst (Base64), zoals bij de docent
function hashNaarTekst(hash){
    return btoa(String.fromCharCode(...new Uint8Array(hash)))
}


// Login aanmaken voor een zorgverlener. Gebruik in de console (F12), bijv.:
//   maakLogin(4, "anna@test.nl", "Geheim123!")
function maakLogin(persoonid, emailadres, wachtwoord){
    const encoder = new TextEncoder()
    return window.crypto.subtle.digest("SHA-256", encoder.encode(wachtwoord))
        .then(hash => $.ajax("/login/insert", {
            data: JSON.stringify({
                "persoonid": persoonid,
                "emailadres": emailadres,
                "wachtwoord": hashNaarTekst(hash)
            }),
            contentType: "application/json",
            dataType: 'json',
            type: "POST"
        }))
        .then(result => console.log("Login aangemaakt:", result))
        .catch(fout => console.error("Login aanmaken mislukt:", fout.responseText || fout))
}
