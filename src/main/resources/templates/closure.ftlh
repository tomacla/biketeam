<#ftl output_format="HTML">
<#include "_includes_head.ftlh">

<#assign adminTeams = (_closure_admin_teams![])>
<#assign pedalons = (pedalonsUrl!'') != ''>

<div class="row pt-2 justify-content-center">

    <div class="col-12 col-lg-9 pb-4">

        <h1 class="h3 mb-3">${_sitename} ferme le ${_closureDate}</h1>

        <div class="alert alert-danger" role="alert">
            Le nom de domaine du site ne sera pas renouvelé : <strong>à partir du ${_closureDate},
            ${_sitename} ne sera plus accessible</strong>. Toutes ses adresses cesseront de fonctionner à cette
            date : les pages des groupes, les liens déjà partagés, les cartes intégrées à d'autres sites et les
            emails envoyés par le site.
        </div>

        <#if pedalons>
            <p>
                D'ici là, le site continue de fonctionner normalement. Les administrateurs d'un groupe ont
                le choix : le migrer vers <a href="${pedalonsUrl}">Pédalons</a>, pour y poursuivre son activité,
                ou simplement exporter ses données pour les conserver ou les reprendre ailleurs.
            </p>
        <#else>
            <p>D'ici là, le site continue de fonctionner normalement.</p>
        </#if>

        <#if adminTeams?size gt 0>
            <div class="border border-danger rounded p-4 mb-4">
                <h2 class="h5">Vos groupes à <#if pedalons>migrer ou à exporter<#else>exporter</#if></h2>
                <p class="mb-2">
                    Vous administrez <#if adminTeams?size gt 1>${adminTeams?size} groupes qui n'ont<#else>un groupe qui n'a</#if>
                    pas encore quitté ${_sitename} :
                </p>
                <ul class="list-group">
                    <#list adminTeams as adminTeam>
                        <li class="list-group-item d-flex flex-wrap align-items-center justify-content-between gap-2">
                            <a class="link-dark" href="<@common.teamUrl adminTeam.id '' />">${adminTeam.name}</a>
                            <span class="d-flex flex-wrap gap-2">
                                <#if pedalons>
                                    <a class="btn btn-sm btn-primary" href="<@common.teamUrl adminTeam.id '/admin/pedalons' />">Migrer vers Pédalons</a>
                                </#if>
                                <a class="btn btn-sm btn-outline-secondary" href="<@common.teamUrl adminTeam.id '/admin/export' />">Exporter les données</a>
                            </span>
                        </li>
                    </#list>
                </ul>
            </div>
        </#if>

        <h2 class="h5 mt-4">Vous administrez un groupe</h2>

        <#if pedalons>
            <p>
                Deux possibilités s'offrent à vous avant le ${_closureDate}, depuis l'administration de votre
                groupe (« Gérer ») : le migrer vers Pédalons, ou en exporter les données. Elles ne s'excluent pas.
            </p>

            <h3 class="h6 mt-3">Migrer le groupe vers Pédalons</h3>
            <p>L'entrée <strong>« Migrer vers Pédalons »</strong> copie le groupe sur Pédalons :</p>
            <ol>
                <li>
                    <strong>Migrer.</strong> Vous êtes redirigé vers Pédalons, où vous vous connectez (ou créez un
                    compte) pour confirmer : ce compte deviendra administrateur du groupe sur Pédalons. Rien ne
                    change ici, et la migration peut être relancée autant de fois que nécessaire.
                </li>
                <li>
                    <strong>Vérifier.</strong> Consultez le bilan de la migration et le groupe tel qu'il apparaît
                    sur Pédalons.
                </li>
                <li>
                    <strong>Basculer.</strong> Quand vous êtes prêt, le bouton « Basculer vers Pédalons » redirige
                    toutes les adresses du groupe vers Pédalons et passe le groupe en lecture seule ici.
                </li>
                <li>
                    <strong>Prévenir vos membres.</strong> Communiquez-leur la nouvelle adresse du groupe : les
                    redirections depuis ${_sitename} s'arrêteront elles aussi le ${_closureDate}.
                </li>
            </ol>
            <p>
                <strong>Sont migrés :</strong> la description, la page FAQ et le logo du groupe, les lieux, les
                parcours, les rides et leurs modèles, les trips et leurs étapes, les publications.
            </p>
            <p>
                <strong>Ne sont pas migrés :</strong> les membres, les inscriptions aux rides et aux trips, les
                inscriptions aux publications, les commentaires, les notes et les favoris de parcours. Vos membres
                rejoindront le groupe sur Pédalons par les moyens habituels (lien d'invitation, adhésion libre).
            </p>
            <p>
                N'attendez pas les derniers jours : vos membres auront besoin de temps pour vous rejoindre sur
                Pédalons. Les espaces personnels se migrent de la même façon.
            </p>
        </#if>

        <#if pedalons><h3 class="h6 mt-3">Ne pas migrer : exporter les données du groupe</h3></#if>
        <p>
            <#if pedalons>Si vous ne souhaitez pas poursuivre sur Pédalons, l'entrée<#else>Dans l'administration
            de votre groupe (« Gérer »), l'entrée</#if> <strong>« Exporter les données »</strong> télécharge une
            archive ZIP du contenu du groupe : la description, la page FAQ et le logo, les lieux, les parcours
            avec leurs traces GPX, les rides et leurs modèles, les trips et leurs étapes, les publications et les
            images. Les données sont au format JSON, accompagnées d'un fichier qui en décrit l'organisation.
        </p>
        <p>
            L'archive ne contient aucune donnée personnelle : ni membres, ni participants, ni messages.
            <#if pedalons>Sans migration, le groupe disparaîtra avec le site le ${_closureDate} : pensez à en
            prévenir vos membres.<#else>Le groupe disparaîtra avec le site le ${_closureDate} : pensez à en
            prévenir vos membres.</#if>
        </p>

        <h2 class="h5 mt-4">Vous êtes membre d'un groupe</h2>

        <ul>
            <#if pedalons>
                <li>
                    Ce sont les administrateurs de votre groupe qui décident de le migrer vers Pédalons ou non.
                    Une fois le groupe basculé, ses adresses mènent à Pédalons ; s'il n'est pas migré, il
                    disparaîtra avec le site.
                </li>
                <li>
                    Votre compte n'est pas transféré : si votre groupe migre, il vous faudra créer un compte sur
                    Pédalons, puis rejoindre le groupe.
                </li>
                <li>
                    Vos inscriptions aux rides et aux trips, vos commentaires, vos notes et vos favoris de parcours
                    ne sont pas repris, pas plus que votre inscription par email aux publications d'un groupe.
                </li>
            <#else>
                <li>
                    Votre compte, vos inscriptions aux rides et aux trips, vos commentaires, vos notes et vos
                    favoris de parcours ne seront plus accessibles après la fermeture.
                </li>
            </#if>
            <li>
                Pensez à télécharger avant le ${_closureDate} les traces GPX que vous souhaitez conserver, et à
                mettre à jour les liens vers ${_sitename} que vous avez enregistrés ou partagés.
            </li>
        </ul>

        <#if (contactEmail!'') != ''>
            <h2 class="h5 mt-4">Une question ?</h2>
            <p>Écrivez-nous à <a href="mailto:${contactEmail}">${contactEmail}</a>.</p>
        </#if>

    </div>

</div>

<#include "_includes_tail.ftlh">
