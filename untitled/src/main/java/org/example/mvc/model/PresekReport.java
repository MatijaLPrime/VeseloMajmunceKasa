package org.example.mvc.model;

import java.util.List;

public class PresekReport {
    public enum PeriodMode {
        DAILY("Daily"),
        MONTHLY("Monthly"),
        YEARLY("Yearly"),
        ALL_TIME("All Time");

        private final String label;

        PeriodMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static class Filter {
        private final PeriodMode periodMode;
        private final String periodValue; // YYYY-MM-DD, YYYY-MM, YYYY, or null
        private final Long waiterId;     // null = all
        private final Long articleId;    // null = all

        public Filter(PeriodMode periodMode, String periodValue, Long waiterId, Long articleId) {
            this.periodMode = periodMode != null ? periodMode : PeriodMode.DAILY;
            this.periodValue = periodValue;
            this.waiterId = waiterId;
            this.articleId = articleId;
        }

        public PeriodMode getPeriodMode() {
            return periodMode;
        }

        public String getPeriodValue() {
            return periodValue;
        }

        public Long getWaiterId() {
            return waiterId;
        }

        public Long getArticleId() {
            return articleId;
        }
    }

    public static class ArticleRow {
        private final long articleId;
        private final String articleName;
        private final int quantitySold;
        private final double revenue;
        private final int receiptCount;

        public ArticleRow(long articleId, String articleName, int quantitySold, double revenue, int receiptCount) {
            this.articleId = articleId;
            this.articleName = articleName;
            this.quantitySold = quantitySold;
            this.revenue = revenue;
            this.receiptCount = receiptCount;
        }

        public long getArticleId() {
            return articleId;
        }

        public String getArticleName() {
            return articleName;
        }

        public int getQuantitySold() {
            return quantitySold;
        }

        public double getRevenue() {
            return revenue;
        }

        public int getReceiptCount() {
            return receiptCount;
        }
    }

    public static class WaiterRow {
        private final long waiterId;
        private final String username;
        private final int receiptCount;
        private final double revenue;

        public WaiterRow(long waiterId, String username, int receiptCount, double revenue) {
            this.waiterId = waiterId;
            this.username = username;
            this.receiptCount = receiptCount;
            this.revenue = revenue;
        }

        public long getWaiterId() {
            return waiterId;
        }

        public String getUsername() {
            return username;
        }

        public int getReceiptCount() {
            return receiptCount;
        }

        public double getRevenue() {
            return revenue;
        }
    }

    private final Filter filter;
    private final int receiptCount;
    private final int itemsSold;
    private final double totalRevenue;
    private final List<ArticleRow> byArticle;
    private final List<WaiterRow> byWaiter;

    public PresekReport(
            Filter filter,
            int receiptCount,
            int itemsSold,
            double totalRevenue,
            List<ArticleRow> byArticle,
            List<WaiterRow> byWaiter
    ) {
        this.filter = filter;
        this.receiptCount = receiptCount;
        this.itemsSold = itemsSold;
        this.totalRevenue = totalRevenue;
        this.byArticle = List.copyOf(byArticle);
        this.byWaiter = List.copyOf(byWaiter);
    }

    public Filter getFilter() {
        return filter;
    }

    public int getReceiptCount() {
        return receiptCount;
    }

    public int getItemsSold() {
        return itemsSold;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public List<ArticleRow> getByArticle() {
        return byArticle;
    }

    public List<WaiterRow> getByWaiter() {
        return byWaiter;
    }
}
