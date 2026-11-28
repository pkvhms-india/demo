<%-- Licensed Materials - Property of IBM IBM Product Name: 5725I02 © Copyright IBM Corp. 2005, 2015 U.S. Government
	Users Restricted Rights: Use, duplication or disclosure restricted by GSA ADP Schedule Contract with IBM Corp. --%>
	<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
		<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
			<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
				<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
					<%@ taglib prefix="security" uri="http://www.springframework.org/security/tags" %>
						<%@ taglib prefix="function" uri="http://tagutils" %>
							<%@ taglib prefix="tr" uri="http://translation" %>
								<%@ taglib uri="http://tiles.apache.org/tags-tiles" prefix="tiles" %>

									<%
									response.setHeader("Cache-Control", "no-cache, max-age=0, must-revalidate, no-store");
									response.setHeader("Pragma", "no-cache");
									response.setDateHeader("Expires", 0);
									%>