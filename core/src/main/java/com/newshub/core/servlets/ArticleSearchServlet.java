package com.newshub.core.servlets;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.jcr.Session;
import javax.servlet.Servlet;
import javax.servlet.ServletException;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ResourceResolver;

import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.day.cq.search.Query;
import com.day.cq.search.QueryBuilder;
import com.day.cq.search.result.SearchResult;
import com.day.cq.search.result.Hit;
import com.day.cq.search.PredicateGroup;

import org.json.JSONArray;
import org.json.JSONObject;

@Component(
        service = Servlet.class,
        property = {
                "sling.servlet.paths=/bin/newshub/search",
                "sling.servlet.methods=" + HttpConstants.METHOD_GET
        }
)
public class ArticleSearchServlet extends SlingAllMethodsServlet {
    @Reference
    private QueryBuilder queryBuilder;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws ServletException, IOException {
        String keyword = request.getParameter("q");

        if (keyword == null || keyword.trim().isEmpty()) {
            response.getWriter().write("Query parameter 'q' is required.");
            return;
        }

        ResourceResolver resolver = request.getResourceResolver();
        Session session = resolver.adaptTo(Session.class);

        Map<String, String> map = new HashMap<>();

        map.put("path", "/content/newshub/en/news");
        map.put("type", "cq:Page");

        map.put("group.p.or", "true");

        map.put("group.1_property", "jcr:content/jcr:title");
        map.put("group.1_property.value", "%" + keyword + "%");
        map.put("group.1_property.operation", "like");

        map.put("group.2_property", "jcr:content/subtitle");
        map.put("group.2_property.value", "%" + keyword + "%");
        map.put("group.2_property.operation", "like");

        map.put("orderby", "@jcr:content/publishDate");
        map.put("orderby.sort", "desc");

        map.put("p.limit", "10");

        Query query = queryBuilder.createQuery(
                PredicateGroup.create(map),
                session
        );

        SearchResult result = query.getResult();

        JSONArray articles = new JSONArray();

        try {
            for (Hit hit : result.getHits()) {

                JSONObject article = new JSONObject();

                article.put("path", hit.getPath());
                article.put("title",
                        hit.getProperties().get("jcr:title", String.class));
                article.put("subtitle",
                        hit.getProperties().get("subtitle", String.class));

                articles.put(article);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        response.setContentType("application/json");
        response.getWriter().write(articles.toString());
    }
}