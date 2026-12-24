"""Configuration depuis un poste de confiance avec Python 3 et GitHub CLI."""
import getpass
import json
import re
import subprocess
import sys
from urllib.request import Request, build_opener, HTTPRedirectHandler
from urllib.error import HTTPError, URLError

REPO = "kenzimayaka-glitch/NAXA"
BRANCH = "bulk/controle-20261224"

class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def github(*args, value=None):
    return subprocess.run(["gh", *args], input=value, capture_output=True, text=True, check=True).stdout.strip()

def verify(account, token):
    if not re.fullmatch("[0-9a-f]{32}", account) or not token or any(c.isspace() for c in token):
        raise ValueError("Identifiant ou jeton invalide")
    opener=build_opener(NoRedirect)
    for endpoint in ["workers/scripts","pages/projects"]:
        req=Request(f"https://api.cloudflare.com/client/v4/accounts/{account}/{endpoint}",
                    headers={"Authorization":"Bearer "+token})
        with opener.open(req, timeout=20) as response:
            if json.load(response).get("success") is not True:
                raise ValueError("Accès refusé")
        print(endpoint, "lecture confirmée")

def main():
    if not sys.stdin.isatty():
        sys.exit("Exécuter dans un terminal interactif de confiance.")
    if github("api","user","--jq",".login","--hostname","github.com")!="kenzimayaka-glitch":
        sys.exit("Sélectionner le compte kenzimayaka-glitch dans GitHub CLI.")
    if github("api","repos/"+REPO,"--hostname","github.com","--jq",".private and .permissions.admin")!="true":
        sys.exit("Dépôt privé ou accès administrateur non confirmé.")
    account=input("Identifiant du compte Cloudflare NAXA (32 caractères) : ").strip()
    token=getpass.getpass("Jeton Cloudflare limité à Workers Scripts et Pages (saisie masquée) : ").strip()
    verify(account,token)
    print("Destination",REPO,"— aucun déploiement.")
    for key,value in [("CLOUDFLARE_ACCOUNT_ID",account),("CLOUDFLARE_API_TOKEN",token)]:
        github("secret","set",key,"--repo","github.com/"+REPO,value=value)
        print(key,"enregistré")
    print("Accès en lecture confirmé. Les droits de publication restent à tester séparément.")

if __name__=="__main__":
    try:
        main()
    except HTTPError as err:
        sys.exit("Cloudflare HTTP "+str(err.code)+" — vérifier les accès au compte.")
    except (ValueError,URLError,OSError,subprocess.CalledProcessError):
        sys.exit("Échec de la configuration. Vérifier le réseau, le jeton et la session gh. Aucun secret affiché.")
