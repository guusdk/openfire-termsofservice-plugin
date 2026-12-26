<%@ page
    import="org.igniterealtime.openfire.plugin.termsofservice.TermsOfServicePlugin,
        org.igniterealtime.openfire.plugin.termsofservice.acceptance.AcceptanceMechanism,
        org.igniterealtime.openfire.plugin.termsofservice.acceptance.TosAcceptanceRecord,
        org.igniterealtime.openfire.plugin.termsofservice.acceptance.TosAcceptanceService,
        org.igniterealtime.openfire.plugin.termsofservice.document.TosDocument,
        org.igniterealtime.openfire.plugin.termsofservice.document.TosDocumentService,
        org.jivesoftware.admin.FlashMessageTag,
        org.jivesoftware.openfire.XMPPServer,
        org.jivesoftware.util.ParamUtils,
        org.slf4j.LoggerFactory,
        java.util.HashMap,
        java.util.List,
        java.util.Map,
        java.util.Optional,
        java.util.stream.Collectors"
    errorPage="error.jsp"%>
<%@ page import="java.nio.charset.StandardCharsets" %>
<%@ page import="java.net.URLEncoder" %>

<%@ taglib uri="admin" prefix="admin" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt"%>
<jsp:useBean id="webManager" class="org.jivesoftware.util.WebManager" />
<%
    webManager.init(pageContext);
    final String username = ParamUtils.getParameter(request, "username");
    if (username == null || username.isBlank()) {
        // When Openfire refuses a form, it redirects to this page without the username. Only show why it was refused.
        final boolean formRefused = session.getAttribute(FlashMessageTag.ERROR_MESSAGE_KEY) != null;
        pageContext.setAttribute("formRefused", formRefused);
        if (!formRefused) {
            // Not using sendError(): the page that it shows cannot display the characters of every language.
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
%>
<html>
<head>
    <title><fmt:message key="termsofservice.user.pageTitle"/></title>
    <meta name="pageID" content="user-summary"/>
</head>
<body>
<c:choose>
    <c:when test="${formRefused}"><admin:FlashMessage/></c:when>
    <c:otherwise><admin:infobox type="error"><fmt:message key="termsofservice.user.error.noUsername"/></admin:infobox></c:otherwise>
</c:choose>
</body>
</html>
<%
        return;
    }

    final TermsOfServicePlugin plugin = (TermsOfServicePlugin) XMPPServer.getInstance().getPluginManager()
        .getPluginByName("Terms of Service").orElseThrow();
    final TosAcceptanceService acceptanceService = plugin.getAcceptanceService();
    final TosDocumentService documentService = plugin.getDocumentService();

    // Values stored in "errors" are i18n keys (resolved via <fmt:message> below).
    final Map<String, String> errors = new HashMap<>();

    final boolean recordAcceptance = request.getParameter("recordAcceptance") != null;
    // Openfire verifies the token of every request except GET. Therefore, only a POST request may change something.
    final boolean refused = recordAcceptance && !"POST".equals(request.getMethod());
    if (refused) {
        LoggerFactory.getLogger(TermsOfServicePlugin.class).debug("Refusing to record acceptance: the request from {} uses method {} instead of POST.", request.getRemoteAddr(), request.getMethod());
        errors.put("notSaved", "termsofservice.error.notSaved");
    } else if (recordAcceptance) {
        final String versionToAccept = ParamUtils.getParameter(request, "versionToAccept");
        if (versionToAccept == null || versionToAccept.isBlank()) {
            errors.put("versionToAccept", "termsofservice.user.error.chooseVersion");
        } else {
            final Optional<TosDocument> documentToAccept = documentService.getByVersion(versionToAccept);
            if (documentToAccept.isEmpty()) {
                errors.put("versionToAccept", "termsofservice.user.error.versionGone");
            } else if (!documentToAccept.get().isAcceptable()) {
                LoggerFactory.getLogger(TermsOfServicePlugin.class).debug("Refusing to record the acceptance of version '{}' by user '{}': it is a draft.", versionToAccept, username);
                errors.put("versionToAccept", "termsofservice.user.error.chooseVersion");
            }
        }
        if (errors.isEmpty()) {
            acceptanceService.recordAcceptance(username, versionToAccept, AcceptanceMechanism.ADMIN.label());
            webManager.logEvent("recorded terms of service acceptance on behalf of user " + username, "username = " + username + "\nversion = " + versionToAccept);
            response.sendRedirect("termsofservice-user.jsp?username=" + URLEncoder.encode(username, StandardCharsets.UTF_8) + "&recorded=true");
            return;
        }
    }

    pageContext.setAttribute("errors", errors);
    pageContext.setAttribute("username", username);

    final List<TosAcceptanceRecord> history = acceptanceService.getAcceptanceHistory(username);
    pageContext.setAttribute("history", history);

    final List<TosDocument> acceptableDocuments = documentService.getAll().stream().filter(TosDocument::isAcceptable).collect(Collectors.toList());
    pageContext.setAttribute("acceptableDocuments", acceptableDocuments);
    pageContext.setAttribute("currentVersion", documentService.getCurrent().map(TosDocument::getVersion).orElse(null));
%>
<html>
<head>
    <title><fmt:message key="termsofservice.user.pageTitle"/></title>
    <meta name="subPageID" content="termsofservice-user"/>
    <meta name="extraParams" content="<%= "username="+URLEncoder.encode(username, StandardCharsets.UTF_8) %>"/>
</head>
<body>

<admin:FlashMessage/>

<c:if test="${param.recorded eq 'true'}">
    <admin:infobox type="success"><fmt:message key="termsofservice.user.recorded"/></admin:infobox>
</c:if>
<c:if test="${not empty errors['notSaved']}">
    <admin:infobox type="error"><fmt:message key="${errors['notSaved']}"/></admin:infobox>
</c:if>
<c:if test="${not empty errors['versionToAccept']}">
    <admin:infobox type="error"><fmt:message key="${errors['versionToAccept']}"/></admin:infobox>
</c:if>

<fmt:message key="termsofservice.user.history.title" var="historyTitle"><fmt:param value="${username}"/></fmt:message>
<admin:contentBox title="${historyTitle}">
    <table class="jive-table" cellpadding="3" cellspacing="0" border="0" width="100%">
        <thead>
        <tr>
            <th><fmt:message key="termsofservice.table.version"/></th>
            <th><fmt:message key="termsofservice.user.table.currentlyApplicable"/></th>
            <th><fmt:message key="termsofservice.user.table.mechanism"/></th>
            <th><fmt:message key="termsofservice.user.table.acceptedAt"/></th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="record" items="${history}">
            <tr>
                <td><c:out value="${record.version}"/></td>
                <td><c:if test="${record.version eq currentVersion}"><fmt:message key="termsofservice.user.table.yes"/></c:if></td>
                <td>
                    <c:choose>
                        <c:when test="${record.mechanism eq 'SASL2_TASK' or record.mechanism eq 'ADMIN'}"><fmt:message key="termsofservice.mechanism.${record.mechanism}"/></c:when>
                        <c:otherwise><c:out value="${record.mechanism}"/></c:otherwise> <%-- A label that was chosen by something other than this plugin. --%>
                    </c:choose>
                </td>
                <td><fmt:formatDate value="${record.acceptedAt}" pattern="yyyy-MM-dd HH:mm:ss"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty history}">
            <tr><td colspan="4"><fmt:message key="termsofservice.user.history.none"/></td></tr>
        </c:if>
        </tbody>
    </table>
</admin:contentBox>

<fmt:message key="termsofservice.user.record.title" var="recordTitle"/>
<admin:contentBox title="${recordTitle}">
    <p>
        <fmt:message key="termsofservice.user.record.help"/>
    </p>
    <fmt:message key="termsofservice.user.record.confirm" var="confirmMsg"><fmt:param value="${username}"/></fmt:message>
    <fmt:message key="termsofservice.user.record.submit" var="submitLabel"/>
    <form action="termsofservice-user.jsp" method="post">
        <input type="hidden" name="csrf" value="<c:out value="${csrf}"/>"/>
        <input type="hidden" name="username" value="<c:out value="${username}"/>"/>
        <table>
            <tr>
                <td><label for="versionToAccept"><fmt:message key="termsofservice.user.record.versionLabel"/></label></td>
                <td>
                    <select id="versionToAccept" name="versionToAccept">
                        <c:forEach var="doc" items="${acceptableDocuments}">
                            <option value="<c:out value="${doc.version}"/>" ${doc.version eq currentVersion ? 'selected' : ''}>
                                <c:out value="${doc.version}"/> (<fmt:message key="termsofservice.status.${doc.status}"/>)
                            </option>
                        </c:forEach>
                    </select>
                </td>
            </tr>
        </table>
        <input type="submit" name="recordAcceptance" value="<c:out value="${submitLabel}"/>"
               data-confirm="<c:out value="${confirmMsg}"/>" onclick="return confirm(this.getAttribute('data-confirm'));"/>
    </form>
</admin:contentBox>

</body>
</html>
