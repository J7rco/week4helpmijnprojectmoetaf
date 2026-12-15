



function submitLogin(){
    const encoder = new TextEncoder()
    const encodedText = encoder.encode(document.getElementById("ww-input").value)
    const emailadres = document.getElementById("email-input").value

    window.crypto.subtle.digest("SHA-256", encodedText)
        .then(wachtwoord => sendLogin(emailadres, wachtwoord))
        .then(data => {
            processPersoonID(data)
        })
        .catch(function(){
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

    sessionStorage.setItem("persoonID", persoonID)
    sessionStorage.setItem("artsID", persoonID)
    window.location.href = "/home"
}


function hashNaarTekst(hash){
    return btoa(String.fromCharCode(...new Uint8Array(hash)))
}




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
