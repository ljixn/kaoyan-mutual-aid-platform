(function(window) {
    var frontBase = (window.FRONT_BASE || '/postgraduate/front/').replace(/\/?$/, '/');
    var basePath = frontBase + 'img/covers/';
    var fallbackRules = [{
        file: 'math.svg', keywords: ['数学', '高数', '线代', '线性代数', '概率', '微积分']
    }, {
        file: 'english.svg', keywords: ['英语', '英文', '作文', '词汇', '阅读']
    }, {
        file: 'politics.svg', keywords: ['政治', '时政', '毛中特', '思修']
    }, {
        file: 'cs.svg', keywords: ['计算机', '数据结构', '操作系统', '网络', '组成原理', '编程', '软件']
    }, {
        file: 'education.svg', keywords: ['教育', '教学']
    }, {
        file: 'literature.svg', keywords: ['文学', '汉语', '语文']
    }, {
        file: 'psychology.svg', keywords: ['心理']
    }, {
        file: 'management.svg', keywords: ['管理']
    }];
    var generalCovers = ['general-a.svg', 'general-b.svg', 'general-c.svg'];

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
        if (picture) {
            if (/^(https?:|data:|\/)/i.test(picture)) {
                return picture;
            }
            if (picture.indexOf('img/') === 0) {
                return frontBase + picture;
            }
            return picture;
        }
        haystack = [
            stringify(item && (item.title || item.name || item.goodName)),
            stringify(item && item.categoryName),
            stringify(item && item.introduction)
        ].join(' ');

        for (var i = 0; i < fallbackRules.length; i++) {
            var match = fallbackRules[i];
            for (var j = 0; j < match.keywords.length; j++) {
                if (haystack.indexOf(match.keywords[j]) !== -1) {
                    return basePath + match.file;
                }
            }
        }

        var hash = 0;
        for (var k = 0; k < haystack.length; k++) {
            hash = (hash * 31 + haystack.charCodeAt(k)) | 0;
        }
        return basePath + generalCovers[Math.abs(hash) % generalCovers.length];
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

    window.resolveFrontPicture = function(picture, name, categoryName) {
        return resolveCommodityPicture({
            picture: picture,
            name: name,
            title: name,
            categoryName: categoryName
        });
    };
    window.resolveCommodityPicture = resolveCommodityPicture;
    window.withResolvedCommodityPicture = withResolvedCommodityPicture;
    window.withResolvedCommodityPictures = withResolvedCommodityPictures;
})(window);
