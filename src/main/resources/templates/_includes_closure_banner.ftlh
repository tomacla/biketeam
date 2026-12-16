<#--
    Bandeau d'annonce de la fermeture du site (SITE_CLOSURE_DATE), reserve aux administrateurs
    d'au moins un groupe - ou espace personnel - qui n'a pas bascule vers Pedalons : ce sont eux
    qui ont quelque chose a faire avant l'echeance, migrer vers Pedalons ou, s'ils ne le souhaitent
    pas, exporter les donnees du groupe. Tout le monde peut lire la page /fermeture.

    Masquable pour la session seulement (sessionStorage), comme le bandeau de completion de
    compte : il revient a la prochaine visite, l'echeance ne doit pas se faire oublier.

    Le bandeau est cache par defaut (style="display:none") et revele par le script : sans cela,
    un utilisateur qui l'a ferme le verrait reapparaitre le temps du chargement de chaque page.
-->
<#assign _closureMigrateHere = (_pedalonsEnabled!false) && team?? && (_team_admin!false) && !(team.pedalonsState??)>
<div id="closure-banner" class="alert alert-danger alert-dismissible border-0 rounded-0 mb-0 py-2" role="alert" style="display:none">
    <div class="container d-flex flex-wrap align-items-center justify-content-between gap-2">
        <div>
            <i class="bi bi-exclamation-octagon-fill"></i>
            <strong>${_sitename} ne sera plus accessible à partir du ${_closureDate}.</strong>
            <#if (_pedalonsEnabled!false)>
                Migrez <#if _closure_admin_teams?size gt 1>vos groupes<#else>votre groupe</#if> vers Pédalons
                ou exportez <#if _closure_admin_teams?size gt 1>leurs<#else>ses</#if> données avant cette date.
            <#else>
                Exportez les données de <#if _closure_admin_teams?size gt 1>vos groupes<#else>votre groupe</#if> avant cette date.
            </#if>
        </div>
        <div class="d-flex flex-wrap gap-2 flex-shrink-0">
            <#if _closureMigrateHere>
                <a class="btn btn-sm btn-dark" href="<@common.teamUrl team.id '/admin/pedalons' />">Migrer ce groupe</a>
            </#if>
            <a class="btn btn-sm <#if _closureMigrateHere>btn-outline-dark<#else>btn-dark</#if>" href="<@common.teamUrl '' '/fermeture' />">En savoir plus</a>
        </div>
    </div>
    <button type="button" class="btn-close p-2" id="closure-banner-close" aria-label="Masquer"></button>
</div>

<script type="text/javascript">
    (function () {
        var KEY = 'biketeam.closureBannerDismissed';
        var banner = document.getElementById('closure-banner');
        if (!banner) {
            return;
        }
        var dismissed = false;
        try {
            dismissed = window.sessionStorage.getItem(KEY) === '1';
        } catch (e) {
            // sessionStorage indisponible (navigation privee stricte) : on affiche le bandeau
        }
        if (dismissed) {
            banner.parentNode.removeChild(banner);
            return;
        }
        banner.style.display = '';
        document.getElementById('closure-banner-close').addEventListener('click', function () {
            try {
                window.sessionStorage.setItem(KEY, '1');
            } catch (e) {
                // rien a memoriser : le bandeau reviendra au prochain chargement
            }
            banner.parentNode.removeChild(banner);
        });
    })();
</script>
