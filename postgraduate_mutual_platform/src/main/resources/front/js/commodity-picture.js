(function(window) {
    var basePath = '/postgraduate/front/img/commodity/books/';
    var fallbackRules = [{
        file: 'li-yongle-linear-algebra.png',
        keywords: ['李永乐', '线代', '线性代数']
    }, {
        file: 'kaoyan-math-review.png',
        keywords: ['数学', '高数', '概率论']
    }, {
        file: 'kaoyan-english-exam-analysis.png',
        keywords: ['英语', '真题', '阅读']
    }, {
        file: 'politics-memorization-handbook.png',
        keywords: ['政治', '背诵', '冲刺']
    }];

    function stringify(value) {
        return value ? value.toString() : '';
    }

    function firstPicture(picture) {
        var value = stringify(picture).trim();
        if (!value) {
            return '';
        }
        return value.split(',')[0];
    }

    function resolveCommodityPicture(item) {
        var picture = firstPicture(item && item.picture);
        var haystack;
        var match;
        var i;
        var j;

        if (picture) {
            return picture;
        }

        haystack = [
            stringify(item && item.name),
            stringify(item && item.categoryName),
            stringify(item && item.introduction)
        ].join(' ');

        for (i = 0; i < fallbackRules.length; i++) {
            match = fallbackRules[i];
            for (j = 0; j < match.keywords.length; j++) {
                if (haystack.indexOf(match.keywords[j]) !== -1) {
                    return basePath + match.file;
                }
            }
        }

        return basePath + 'generic-book-cover.png';
    }

    function withResolvedCommodityPicture(item) {
        if (!item) {
            return item;
        }
        item.picture = resolveCommodityPicture(item);
        return item;
    }

    function withResolvedCommodityPictures(list) {
        return (list || []).map(function(item) {
            return withResolvedCommodityPicture(item);
        });
    }

    window.resolveCommodityPicture = resolveCommodityPicture;
    window.withResolvedCommodityPicture = withResolvedCommodityPicture;
    window.withResolvedCommodityPictures = withResolvedCommodityPictures;
})(window);
