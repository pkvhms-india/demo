function setTable(what) {
    if (document.getElementById("uniquetable").style.display == "none") {
        document.getElementById("uniquetable").style.display = "table";
    }
    else if (document.getElementById("uniquetable").style.display == "table") {
        document.getElementById("uniquetable").style.display = "none";
    } else {
        document.getElementById("uniquetable").style.display = "table";
    }
}