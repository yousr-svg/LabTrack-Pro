# Protocole réseau

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
Chaque message contient quatre octets de longueur signée en ordre réseau, puis exactement ce nombre d’octets JSON UTF-8. Longueur admise de 1 à 8 000 000. Le client utilise un identifiant UUID et n’émet qu’une demande à la fois. Les champs de args sont des chaînes. Les dates sont au format yyyy-MM-dd et les montants utilisent le point.

```json
{"id":"9097e5bd-7550-492b-8ca8-a451731454d5","op":"PING","args":{"version":"7"}}
{"id":"9097e5bd-7550-492b-8ca8-a451731454d5","ok":true,"message":"OK","version":7,"data":null}
```

| Commandes | Sens |
|---|---|
| AUTH_LOGIN, READ, PING | email et secret, lecture complète, contrôle de version |
| AJOUT, MODIFIER, ARCHIVER, CATEGORIE, LIEU | Parc et référentiels |
| PERSONNE, MODIFIER_PERSONNE, SUSPENDRE, COMPTE, ACCES, REGLES | Administration |
| DEMANDE, ATTENTE, ACCEPTER, REFUSER | Réservation et file d’attente |
| VERIFIER, PRET | code, matricule, debut, echeance et motif |
| PROLONGER, VALIDER, REJETER, SIGNALER_RETOUR, RETOUR | id de prêt et selon le cas prolongation, apres, observations |
| PANNE, SUIVI | Signalement et transition de maintenance |
| INVENTAIRE, SCAN, CLOTURE | Périmètre puis id de session et code |
| APERCU, IMPORT, LU | table et csv, ou lecture des notifications |

Le serveur associe l’identité à la socket, sans jeton côté client. Déconnexion par fermeture de la socket. Expiration applicative après 30 minutes hors PING. Délai de connexion 4 s, lecture côté client 30 s, côté serveur 120 s. Un PING est émis toutes les trois secondes. Une version différente entraîne le renvoi des données autorisées. La synchronisation est donc périodique. Toute erreur métier renvoie ok=false, un message et data=null. Les erreurs de transport ramènent à la connexion.

## Réseau local

Par défaut, les échanges applicatifs sont en clair sur 127.0.0.1 uniquement. Un bind externe active le serveur TLS. Configurer LAB_BIND avec l’adresse privée du serveur, LAB_HOST avec son nom DNS côté client et LAB_TLS=true des deux côtés. Fournir au serveur un certificat avec ce nom en SAN via les propriétés JVM javax.net.ssl.keyStore et javax.net.ssl.keyStorePassword. Côté client, utiliser un magasin de confiance contenant l’autorité via javax.net.ssl.trustStore et javax.net.ssl.trustStorePassword. Protéger les secrets hors du dépôt et limiter le pare-feu au sous-réseau autorisé. Conserver MySQL sur la boucle locale. Ne pas exposer la base de démonstration. Le scénario multi-postes TLS n’a pas été exécuté.
